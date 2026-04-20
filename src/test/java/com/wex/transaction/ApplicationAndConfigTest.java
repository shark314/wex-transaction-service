package com.wex.transaction;

import com.wex.transaction.config.H2ConsoleConfig;
import org.h2.server.web.JakartaWebServlet;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.web.client.RestTemplate;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

class ApplicationAndConfigTest {

    @Test
    void mainDelegatesToSpringApplicationRun() {
        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            Application.main(new String[]{"--spring.main.web-application-type=none"});

            springApplication.verify(() -> SpringApplication.run(Application.class, new String[]{"--spring.main.web-application-type=none"}));
        }
    }

    @Test
    void restTemplateBeanCreatesPlainRestTemplate() {
        RestTemplate restTemplate = new Application().restTemplate();

        assertInstanceOf(RestTemplate.class, restTemplate);
    }

    @Test
    void h2ConsoleServletRegistrationUsesExpectedMappingAndInitParams() {
        H2ConsoleConfig config = new H2ConsoleConfig();
        DataSource dataSource = mock(DataSource.class);

        ServletRegistrationBean<JakartaWebServlet> registrationBean = config.h2ConsoleServlet(dataSource);

        assertEquals("/h2-console/*", registrationBean.getUrlMappings().iterator().next());
        assertEquals("false", registrationBean.getInitParameters().get("webAllowOthers"));
        assertEquals("false", registrationBean.getInitParameters().get("trace"));
    }
}
