package org.apache.struts.spring;

import jakarta.servlet.http.HttpSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.apache.struts.Globals;
import org.apache.struts.action.Action;
import org.apache.struts.action.ActionMessage;
import org.apache.struts.action.ActionMessages;
import org.apache.struts.action.ActionServlet;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Unit tests for session-cached message cleanup and the session save API.
 */
class CachedMessagesTest {

    private RequestProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new RequestProcessor(new ActionServlet(),
            new StrutsInstanceResolver());
    }

    private ActionMessages messages() {
        ActionMessages messages = new ActionMessages();
        messages.add(ActionMessages.GLOBAL_MESSAGE,
            new ActionMessage("test.message"));
        return messages;
    }

    @Test
    void removesAccessedMessages() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        HttpSession session = request.getSession();
        ActionMessages message = messages();
        message.get();
        session.setAttribute(Globals.MESSAGE_KEY, message);
        ActionMessages error = messages();
        error.get();
        session.setAttribute(Globals.ERROR_KEY, error);

        processor.processCachedMessages(request,
            new MockHttpServletResponse());

        assertNull(session.getAttribute(Globals.MESSAGE_KEY));
        assertNull(session.getAttribute(Globals.ERROR_KEY));
    }

    @Test
    void keepsUnaccessedMessages() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        HttpSession session = request.getSession();
        ActionMessages message = messages();
        ActionMessages error = messages();
        session.setAttribute(Globals.MESSAGE_KEY, message);
        session.setAttribute(Globals.ERROR_KEY, error);

        processor.processCachedMessages(request,
            new MockHttpServletResponse());

        assertSame(message, session.getAttribute(Globals.MESSAGE_KEY));
        assertSame(error, session.getAttribute(Globals.ERROR_KEY));
    }

    @Test
    void sessionSaveMessagesReplacesAndClears() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        HttpSession session = request.getSession();
        SavingAction action = new SavingAction();
        ActionMessages messages = messages();

        action.save(session, messages);
        assertSame(messages, session.getAttribute(Globals.MESSAGE_KEY));

        action.save(session, new ActionMessages());
        assertNull(session.getAttribute(Globals.MESSAGE_KEY));
    }

    static class SavingAction extends Action {
        void save(HttpSession session, ActionMessages messages) {
            saveMessages(session, messages);
        }

        @Override
        public org.apache.struts.action.ActionForward execute(
            org.apache.struts.action.ActionMapping mapping,
            org.apache.struts.action.ActionForm form,
            jakarta.servlet.http.HttpServletRequest request,
            jakarta.servlet.http.HttpServletResponse response) {
            return null;
        }
    }
}
