package org.apache.struts.action;

import java.util.Iterator;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.apache.struts.Globals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the completed action and message convenience API.
 */
class ActionApiTest {

    private static ActionMessages messages(String value) {
        ActionMessages result = new ActionMessages();
        result.add("field", new ActionMessage(value));
        return result;
    }

    @Test
    void addErrorsMergesExistingAndNewErrors() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(Globals.ERROR_KEY, messages("one"));
        TestAction action = new TestAction();

        action.addErrors(request, messages("two"));

        ActionMessages errors =
            (ActionMessages) request.getAttribute(Globals.ERROR_KEY);
        assertEquals(2, errors.size());
        assertEquals(2, errors.size("field"));
    }

    @Test
    void addMessagesMergesExistingAndNewMessages() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        TestAction action = new TestAction();

        action.addMessages(request, messages("one"));
        action.addMessages(request, messages("two"));

        ActionMessages result =
            (ActionMessages) request.getAttribute(Globals.MESSAGE_KEY);
        assertEquals(2, result.size());
    }

    @Test
    void gettersReturnExistingOrEmptyCollections() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        TestAction action = new TestAction();

        assertTrue(action.getErrors(request).isEmpty());
        assertTrue(action.getMessages(request).isEmpty());

        ActionMessages errors = messages("error");
        request.setAttribute(Globals.ERROR_KEY, errors);
        assertSame(errors, action.getErrors(request));
    }

    @Test
    void generateTokenReturnsValue() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        TestAction action = new TestAction();

        assertNotNull(action.token(request));
    }

    @Test
    void setLocaleStoresSessionLocale() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        TestAction action = new TestAction();

        action.locale(request, Locale.GERMANY);

        assertSame(Locale.GERMANY,
            request.getSession().getAttribute(Globals.LOCALE_KEY));
    }

    @Test
    void defaultExecuteReturnsNull() throws Exception {
        Action action = new Action();
        assertNull(action.execute(new ActionMapping(), null,
            new MockHttpServletRequest(), new MockHttpServletResponse()));
    }

    @Test
    void messageCopyPreservesPropertiesAndOrder() {
        ActionMessages original = new ActionMessages();
        original.add("second", new ActionMessage("two"));
        original.add("first", new ActionMessage("one"));

        ActionMessages copy = new ActionMessages(original);

        assertEquals(2, copy.size());
        Iterator<String> properties = copy.properties();
        assertEquals("second", properties.next());
        assertEquals("first", properties.next());
    }

    @Test
    void errorCopyPreservesPropertySpecificErrors() {
        ActionErrors original = new ActionErrors();
        original.add("field", new ActionMessage("required"));

        ActionErrors copy = new ActionErrors(original);

        assertEquals(1, copy.size("field"));
        assertTrue(copy.get("field").hasNext());
    }

    static class TestAction extends Action {
        void addErrors(MockHttpServletRequest request, ActionMessages errors) {
            super.addErrors(request, errors);
        }

        void addMessages(MockHttpServletRequest request,
            ActionMessages messages) {
            super.addMessages(request, messages);
        }

        ActionMessages getErrors(MockHttpServletRequest request) {
            return super.getErrors(request);
        }

        ActionMessages getMessages(MockHttpServletRequest request) {
            return super.getMessages(request);
        }

        String token(MockHttpServletRequest request) {
            return super.generateToken(request);
        }

        void locale(MockHttpServletRequest request, Locale locale) {
            super.setLocale(request, locale);
        }
    }
}
