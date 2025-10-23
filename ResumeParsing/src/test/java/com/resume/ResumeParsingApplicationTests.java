package com.resume;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ResumeParsingApplicationTests {

    @Test
    void contextLoads() {
        // ✅ Ensures Spring context loads without exceptions
        assertThat(true).isTrue();
    }

    @Test
    void mainMethodRunsWithoutErrors() {
        // ✅ Verify that main() can be called and triggers SpringApplication.run
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            ResumeParsingApplication.main(new String[]{});
            mocked.verify(() -> SpringApplication.run(ResumeParsingApplication.class, new String[]{}));
        }
    }
}
