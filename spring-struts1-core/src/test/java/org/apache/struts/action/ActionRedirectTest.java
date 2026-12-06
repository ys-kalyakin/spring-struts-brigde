package org.apache.struts.action;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import org.apache.struts.util.RequestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of {@link ActionRedirect}: the redirect flag, runtime
 * parameters, encoding, anchors, copying an existing forward and request
 * parameter population.
 */
class ActionRedirectTest {

    @Test
    void constructorsEnableRedirect() {
        assertTrue(new ActionRedirect().getRedirect());
        assertTrue(new ActionRedirect("/path.do").getRedirect());
        assertTrue(new ActionRedirect("done", "/path.do", "/admin")
            .getRedirect());

        ActionForward forward = new ActionForward("/path.do", false);
        assertTrue(new ActionRedirect(forward).getRedirect());
    }

    @Test
    void namedConstructorCopiesNamePathAndModule() {
        ActionRedirect redirect =
            new ActionRedirect("done", "/path.do", "/admin");

        assertEquals("done", redirect.getName());
        assertEquals("/path.do", redirect.getOriginalPath());
        assertEquals("/admin", redirect.getModule());
    }

    @Test
    void parametersAreAppendedAndEncoded() {
        String path = new ActionRedirect("/path.do")
            .addParameter("name", "Ivan Petrov")
            .addParameter("id", 42)
            .getPath();

        assertTrue(path.startsWith("/path.do?"), path);
        assertTrue(path.contains("name=Ivan+Petrov"), path);
        assertTrue(path.contains("id=42"), path);
        assertFalse(path.contains(" "), path);
    }

    @Test
    void existingQueryStringIsPreserved() {
        String path = new ActionRedirect("/path.do?mode=edit")
            .addParameter("id", 1)
            .getPath();

        assertEquals("/path.do?mode=edit&id=1", path);
    }

    @Test
    void repeatedParameterNamesProduceRepeatedParameters() {
        String path = new ActionRedirect("/path.do")
            .addParameter("tag", "a")
            .addParameter("tag", "b")
            .getPath();

        assertEquals("/path.do?tag=a&tag=b", path);
    }

    @Test
    void stringArrayAddsAllValues() {
        String path = new ActionRedirect("/path.do")
            .addParameter("tag", new String[] { "a", "b" })
            .getPath();

        assertEquals("/path.do?tag=a&tag=b", path);
    }

    @Test
    void anchorIsAppendedAfterParameters() {
        String path = new ActionRedirect("/path.do")
            .addParameter("st", "test")
            .setAnchor("top")
            .getPath();

        assertEquals("/path.do?st=test#top", path);
    }

    @Test
    void nullAnchorClearsTheAnchor() {
        ActionRedirect redirect = new ActionRedirect("/path.do")
            .addParameter("st", "test")
            .setAnchor("top");

        redirect.setAnchor(null);

        assertEquals("/path.do?st=test", redirect.getPath());
    }

    @Test
    void nullParameterValueBecomesEmptyString() {
        String path = new ActionRedirect("/path.do")
            .addParameter("empty", null)
            .getPath();

        assertEquals("/path.do?empty=", path);
    }

    @Test
    void copiesConfigurationFromExistingForward() {
        ActionForward forward =
            new ActionForward("done", "/path.do?param=param1", false);
        forward.setModule("/admin");
        forward.setProperty("key", "value");

        ActionRedirect redirect = new ActionRedirect(forward)
            .addParameter("param", "param2");

        assertTrue(redirect.getRedirect());
        assertEquals("done", redirect.getName());
        assertEquals("/admin", redirect.getModule());
        assertEquals("/path.do?param=param1", redirect.getOriginalPath());
        assertEquals("value", redirect.getProperty("key"));
        assertEquals("/path.do?param=param1&param=param2",
            redirect.getPath());
    }

    @Test
    void populateCopiesSingleAndMultiValuedParameters() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("name", "Ivan Petrov");
        request.addParameter("tag", "a", "b");

        ActionRedirect redirect = new ActionRedirect("/path.do");
        RequestUtils.populate(redirect, request);
        String path = redirect.getPath();

        assertTrue(path.startsWith("/path.do?"), path);
        assertTrue(path.contains("name=Ivan+Petrov"), path);
        assertTrue(path.contains("tag=a&tag=b"), path);
    }
}
