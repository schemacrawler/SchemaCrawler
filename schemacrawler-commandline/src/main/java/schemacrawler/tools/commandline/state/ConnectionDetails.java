package schemacrawler.tools.commandline.state;

import static us.fatehi.utility.Utility.isBlank;
import static us.fatehi.utility.Utility.trimToEmpty;

/**
 * Connection URL and database user name for a connection attempt, for explicit connection tests
 * only. It is not kept on the shell state. The password is deliberately not included.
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
