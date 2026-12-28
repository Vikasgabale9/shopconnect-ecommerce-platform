package com.commerceflow.product.observability;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;

class CorrelationIdFilterTest {
    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void preservesSafeCorrelationIdAndReturnsItInResponse() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/products");
        request.addHeader("X-Correlation-Id", "order-123.trace_a");
        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain((req, res) ->
                assertThat(MDC.get("correlationId")).isEqualTo("order-123.trace_a"));

        filter.doFilter(request, response, chain);

        assertThat(response.getHeader("X-Correlation-Id")).isEqualTo("order-123.trace_a");
        assertThat(MDC.get("correlationId")).isNull();
    }

    @Test
    void replacesUnsafeCorrelationId() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/products");
        request.addHeader("X-Correlation-Id", "bad id\r\nforged: header");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        String generated = response.getHeader("X-Correlation-Id");
        assertThat(generated).isNotBlank().doesNotContain(" ", "\r", "\n");
        assertThat(generated).isNotEqualTo("bad id\r\nforged: header");
    }
}
