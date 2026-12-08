package org.apache.struts.tiles;

import java.util.List;
import java.util.Locale;

import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.struts.action.Action;
import org.apache.struts.action.ActionErrors;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;
import org.apache.struts.action.ActionMessage;
import org.apache.struts.action.ActionMessages;
import org.apache.struts.action.ActionServlet;
import org.apache.struts.action.ForwardingActionForward;
import org.apache.struts.action.RedirectingActionForward;
import org.apache.struts.action.RequestActionMapping;
import org.apache.struts.action.SessionActionMapping;
import org.apache.struts.config.BaseConfig;
import org.apache.struts.config.ConfigHelper;
import org.apache.struts.config.ConfigHelperInterface;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigPostProcessor;
import org.apache.struts.taglib.html.Constants;
import org.apache.struts.util.ImageButtonBean;
import org.apache.struts.util.RequestUtils;
import org.apache.struts.util.ServletContextWriter;

/**
 * Compile-only fixture that exercises the completed public Struts 1 API.
 * Existing application code using these types must compile unchanged.
 */
class ApiCompatibilityFixture {

    static class FixtureAction extends Action {
        void useApi(HttpServletRequest request, ServletResponse response)
            throws Exception {
            addErrors(request, new ActionErrors());
            addMessages(request, new ActionMessages());
            getErrors(request);
            getMessages(request);
            generateToken(request);
            setLocale(request, Locale.GERMANY);
            execute(new ActionMapping(), null, request, response);
            execute(new ActionMapping(), null, (ServletRequest) request,
                response);
            saveMessages(request.getSession(), new ActionMessages());
        }

        @Override
        public ActionForward execute(ActionMapping mapping, ActionForm form,
            HttpServletRequest request, HttpServletResponse response) {
            return new ForwardingActionForward(LOGIN);
        }
    }

    static class FixtureProcessor
        extends org.apache.struts.action.RequestProcessor {
        @Override
        protected boolean processRoles(HttpServletRequest request,
            HttpServletResponse response, ActionMapping mapping)
            throws Exception {
            return super.processRoles(request, response, mapping);
        }

        @Override
        protected Action processActionCreate(HttpServletRequest request,
            HttpServletResponse response, ActionMapping mapping)
            throws Exception {
            return super.processActionCreate(request, response, mapping);
        }
    }

    static class FixtureServlet extends ActionServlet {
        @Override
        protected void initOther() throws ServletException {
            super.initOther();
        }

        @Override
        protected void initModuleFormBeans(ModuleConfig config)
            throws ServletException {
            super.initModuleFormBeans(config);
        }
    }

    static class FixtureMessages extends ActionMessages {
        ActionMessageItem item(List<ActionMessage> messages) {
            return new ActionMessageItem(messages, 0, "property");
        }
    }

    static class FixturePostProcessor implements ModuleConfigPostProcessor {
        @Override
        public void postProcessAfterInitialization(BaseConfig config,
            ModuleConfig moduleConfig) {
        }

        @Override
        public void postProcessAfterInitialization(
            ModuleConfig moduleConfig) {
        }

        @Override
        public void postProcessBeforeInitialization(BaseConfig config,
            ModuleConfig moduleConfig) {
        }
    }

    void useCompletedApi(HttpServletRequest request) throws Exception {
        ConfigHelper helper = new ConfigHelper(null, request, null);
        ConfigHelperInterface helperInterface = helper;
        helperInterface.getActionMessages();
        helperInterface.getMessageResources();
        helperInterface.getServletMapping();

        ImageButtonBean image = new ImageButtonBean("10", "20");
        image.isSelected();
        new ServletContextWriter(null);
        new RedirectingActionForward("/redirect.jsp");
        new RequestActionMapping();
        new SessionActionMapping();
        new FixturePostProcessor();
        new FixtureMessages().item(List.of(new ActionMessage("key")));
        Constants.TOKEN_KEY.length();
        RequestUtils.printableURL(
            new java.net.URL("https://example.org/page"));
        RequestUtils.absoluteURL(request, "/page");
        RequestUtils.serverURL(request);
        new TilesRequestProcessor();
        new RedeployableActionServlet();
    }
}
