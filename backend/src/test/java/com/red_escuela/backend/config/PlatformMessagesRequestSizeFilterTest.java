package com.red_escuela.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class PlatformMessagesRequestSizeFilterTest {

    private static final long LIMIT = 512L * 1024;

    private final PlatformMessagesRequestSizeFilter filter = new PlatformMessagesRequestSizeFilter();

    private MockHttpServletResponse send(String path, int contentLength, MockFilterChain chain) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setRequestURI(path);
        request.setContent(new byte[contentLength]);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        return response;
    }

    @Test
    void requestExactlyAtTheLimitIsPassedAlong() throws Exception {
        MockFilterChain chain = new MockFilterChain();

        MockHttpServletResponse response = send("/platform-sync/messages", (int) LIMIT, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void requestOverTheLimitIsRejectedWithoutReachingTheController() throws Exception {
        MockFilterChain chain = new MockFilterChain();

        MockHttpServletResponse response = send("/platform-sync/messages", (int) LIMIT + 1, chain);

        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(response.getContentAsString()).contains("PLATFORM_MESSAGES_REQUEST_TOO_LARGE");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void otherPathsAreNotLimitedByThisFilter() throws Exception {
        MockFilterChain chain = new MockFilterChain();

        MockHttpServletResponse response = send("/platform-sync/heartbeat", (int) LIMIT + 1, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(chain.getRequest()).isNotNull();
    }
}
