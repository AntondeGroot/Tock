package adg;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.context.annotation.ImportRuntimeHints;

/** Starts Keezen: with {@code main} on its own, or from Tomcat as a WAR. */
@ImportRuntimeHints(NativeImageHints.class)
@SpringBootApplication(
    scanBasePackages = {
      "adg",
      "com.adg.openapi.api" // the REST controllers generated from the OpenAPI spec
    })
public class Application extends SpringBootServletInitializer {

  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }

  @Override
  protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
    return builder.sources(Application.class);
  }
}
