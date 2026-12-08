package org.apache.struts.spring.boot;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.struts.spring.RequestProcessor;

/**
 * Second custom processor fixture, used to prove that an explicit XML
 * <code>processorClass</code> wins over the starter default.
 */
public class OverrideRequestProcessor extends RequestProcessor {

    @Override
    protected boolean processPreprocess(HttpServletRequest request,
        HttpServletResponse response) {
        response.setHeader("X-Test-Processor", "override");
        return true;
    }
}
