package dev.iamkavindu.urlshortner;

import org.springframework.boot.SpringApplication;

public class TestUrlShortnerApplication {

    public static void main(String[] args) {
        SpringApplication.from(Application::main)
                .with(TestcontainersConfiguration.class)
                .run(args);
    }
}
