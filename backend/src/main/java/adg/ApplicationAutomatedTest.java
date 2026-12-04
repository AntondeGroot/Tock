package adg;

import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
// Not a SpringBootServletInitializer: Tomcat starts every initializer in the WAR, and only
// Application should run there.
public class ApplicationAutomatedTest {

  /***
   * This class CANNOT use a main method,
   * otherwise the selenium tests cannot start and stop the server
   */
}
