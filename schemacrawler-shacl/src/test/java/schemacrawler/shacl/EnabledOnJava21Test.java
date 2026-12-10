package schemacrawler.shacl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;

import org.junit.jupiter.api.Test;

@EnabledOnJava21
public class EnabledOnJava21Test {

  @Test
  public void runsOnlyOnJava21OrLater() {
    assertThat(Runtime.version().feature(), greaterThanOrEqualTo(21));
  }
}
