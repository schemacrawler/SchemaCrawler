/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.command.serialize;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.file.Path;
import schemacrawler.serialization.SnapshotFile;
import schemacrawler.tools.command.AbstractSchemaCrawlerCommand;
import schemacrawler.tools.command.serialize.options.SerializationFormat;
import schemacrawler.tools.command.serialize.options.SerializationOptions;
import schemacrawler.tools.formatter.serialize.CatalogSerializer;
import schemacrawler.tools.options.OutputOptionsBuilder;
import us.fatehi.utility.property.PropertyName;

/** Main executor for the serialization integration. */
public final class SerializationCommand extends AbstractSchemaCrawlerCommand<SerializationOptions> {

  static final PropertyName COMMAND =
      new PropertyName("serialize", "Create an offline catalog snapshot");

  public SerializationCommand() {
    super(COMMAND);
  }

  /** {@inheritDoc} */
  @Override
  public void execute() {
    checkCatalog();

    final SerializationFormat serializationFormat =
        SerializationFormat.fromFormat(outputOptions.getOutputFormatValue());

    if (serializationFormat.isBinaryFormat()) {
      // Force a file to be created for binary formats such as Java serialization
      final Path outputFile = outputOptions.getOutputFile(serializationFormat.getFileExtension());

      outputOptions =
          OutputOptionsBuilder.builder(outputOptions).withOutputFile(outputFile).toOptions();

      try {
        new SnapshotFile(outputFile).save(getCatalog());
      } catch (final IOException e) {
        throw new UncheckedIOException("Could not save catalog", e);
      }
    } else {
      final CatalogSerializer catalogSerializer = serializationFormat.newSerializer(getCatalog());
      final Writer out = outputOptions.openNewOutputWriter();
      catalogSerializer.save(out);
      // NOTE: Jackson closes the output writer, so no need for a try-with-resources block
    }
  }
}
