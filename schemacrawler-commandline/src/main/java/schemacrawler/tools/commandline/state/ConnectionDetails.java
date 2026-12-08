package schemacrawler.tools.commandline.state;

import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.trimToEmpty;

/**
 * Connection URL and database user name for a connection. The password is deliberately not
 * included, so that it cannot be reached from the state.
 */
public record ConnectionDetails(String connectionUrl, String databaseUserName) {

  public static final ConnectionDetails NONE = new ConnectionDetails(null, null);

  public ConnectionDetails {
    connectionUrl = trimToEmpty(connectionUrl);
    databaseUserName = trimToEmpty(databaseUserName);
  }

  public boolean isEmpty() {
    return isBlank(connectionUrl) && isBlank(databaseUserName);
  }
}
