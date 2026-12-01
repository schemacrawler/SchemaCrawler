/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2026, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.tools.command.text.embeddeddiagram;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class SVGInserterTest {

  private static final String SVG =
      """
      <?xml version="1.0" encoding="UTF-8" standalone="no"?>
      <!DOCTYPE svg PUBLIC "-//W3C//DTD SVG 1.1//EN"
       "http://www.w3.org/Graphics/SVG/1.1/DTD/svg11.dtd">
      <svg width="100pt" height="50pt"
       viewBox="0.00 0.00 100.00 50.00" xmlns="http://www.w3.org/2000/svg">
      <g id="graph0" class="graph"></g>
      </svg>
      """;

  @Test
  public void insertWithZoomControls(@TempDir final Path tempDir) throws Exception {
    final Path svgFile = tempDir.resolve("diagram.svg");
    Files.writeString(svgFile, SVG, UTF_8);

    final StringWriter writer = new StringWriter();
    new SVGInserter(svgFile).insert(writer);
    final String html = writer.toString();

    // Preamble and fixed dimensions are stripped
    assertThat(html, not(containsString("<?xml")));
    assertThat(html, not(containsString("<!DOCTYPE")));
    assertThat(html, not(containsString("width=\"100pt\"")));
    assertThat(html, containsString("viewBox=\"0.00 0.00 100.00 50.00\""));

    // Zoom controls wrap the SVG
    assertThat(html, containsString("class=\"sc-diagram-toolbar\""));
    assertThat(html, containsString("data-zoom=\"in\""));
    assertThat(html, containsString("data-zoom=\"out\""));
    assertThat(html, containsString("data-zoom=\"reset\""));
    assertThat(html, containsString("<script>"));

    final int viewportStart = html.indexOf("class=\"sc-diagram-viewport\"");
    final int svgStart = html.indexOf("<svg");
    final int svgEnd = html.indexOf("</svg>");
    final int scriptStart = html.indexOf("<script>");
    assertThat(viewportStart, greaterThan(-1));
    assertThat(viewportStart, lessThan(svgStart));
    assertThat(svgEnd, greaterThan(svgStart));
    assertThat(scriptStart, greaterThan(svgEnd));
  }

  @Test
  public void nullArguments(@TempDir final Path tempDir) throws Exception {
    assertThrows(NullPointerException.class, () -> new SVGInserter(null));
    final Path svgFile = tempDir.resolve("diagram.svg");
    Files.writeString(svgFile, SVG, UTF_8);
    assertThrows(NullPointerException.class, () -> new SVGInserter(svgFile).insert(null));
  }
}
