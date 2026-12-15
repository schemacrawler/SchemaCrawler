/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.commandline.utility;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static schemacrawler.tools.commandline.utility.CommandLineUtility.configureCommandLine;
import static schemacrawler.tools.commandline.utility.CommandLineUtility.toCommandSpec;

import org.junit.jupiter.api.Test;
import picocli.CommandLine;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.ParameterException;
import schemacrawler.tools.executable.commandline.PluginCommand;
import us.fatehi.utility.property.PropertyName;

public class CommandLineUtilityListOptionTest {

  public enum Fruit {
    apple,
    sour_cherry,
    plum;

    @Override
    public String toString() {
      return name().replace('_', '-');
    }
  }

  private static CommandLine commandLine() {
    final PluginCommand pluginCommand =
        PluginCommand.newPluginCommand(new PropertyName("fruit", "Fruit"))
            .addOption("fruits", Fruit[].class, "Fruits to pick");
    final CommandSpec spec = toCommandSpec(pluginCommand);
    return configureCommandLine(new CommandLine(spec));
  }

  @Test
  public void anArrayOptionIsSplitAtCommasAndMatchesNamesIgnoringCase() {
    final CommandLine commandLine = commandLine();
    commandLine.parseArgs("--fruits=plum,Sour-Cherry");

    final Object value = commandLine.getParseResult().matchedOption("--fruits").getValue();
    assertThat((Fruit[]) value, is(arrayContaining(Fruit.plum, Fruit.sour_cherry)));
  }

  @Test
  public void aRepeatedOptionIsCollected() {
    final CommandLine commandLine = commandLine();
    commandLine.parseArgs("--fruits", "apple", "--fruits", "plum");

    final Object value = commandLine.getParseResult().matchedOption("--fruits").getValue();
    assertThat((Fruit[]) value, is(arrayContaining(Fruit.apple, Fruit.plum)));
  }

  @Test
  public void anUnknownValueIsRejectedAndTheCandidatesAreListed() {
    final CommandLine commandLine = commandLine();
    final ParameterException e =
        assertThrows(ParameterException.class, () -> commandLine.parseArgs("--fruits=apple,kiwi"));
    assertThat(e.getMessage(), containsString("kiwi"));
    assertThat(e.getMessage(), containsString("sour-cherry"));
    assertThat(commandLine.getUsageMessage(), containsString("any of apple, sour-cherry, plum"));
  }
}
