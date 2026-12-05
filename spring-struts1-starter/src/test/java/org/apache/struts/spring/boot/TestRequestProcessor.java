package org.apache.struts.spring.boot;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.struts.spring.RequestProcessor;

/**
 * Custom request processor fixture of the starter integration test.
 */
public class TestRequestProcessor extends RequestProcessor {

    @Override
    protected boolean processPreprocess(HttpServletRequest request,
        HttpServletResponse response) {
        response.setHeader("X-Test-Processor", "custom");
        return true;
    }
}
