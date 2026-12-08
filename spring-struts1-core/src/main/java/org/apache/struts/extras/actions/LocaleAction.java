package org.apache.struts.extras.actions;

import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.apache.commons.beanutils.PropertyUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.apache.struts.Globals;
import org.apache.struts.action.ActionForm;
import org.apache.struts.action.ActionForward;
import org.apache.struts.action.ActionMapping;

/**
 * Changes the user's locale from the form properties <code>language</code>
 * and <code>country</code>, stores it in the session and forwards to
 * <code>page</code> or the mapping's <code>success</code> forward.
 *
 * <p>Ported from weblegacy/struts1 1.5.x
 * (org.apache.struts.extras.actions.LocaleAction).</p>
 */
public final class LocaleAction extends BaseAction {

    private static final long serialVersionUID = 9133617067776601112L;

    private static final Logger log =
        LoggerFactory.getLogger(LocaleAction.class);

    @Override
    public ActionForward execute(ActionMapping mapping, ActionForm form,
        HttpServletRequest request, HttpServletResponse response)
        throws Exception {
        HttpSession session = request.getSession();
        Locale locale = getLocale(request);

        String language = null;
        String country = null;
        String page = null;

        try {
            language =
                (String) PropertyUtils.getSimpleProperty(form, "language");
            country = (String) PropertyUtils.getSimpleProperty(form, "country");
            page = (String) PropertyUtils.getSimpleProperty(form, "page");
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        boolean isLanguage = ((language != null) && (language.length() > 0));
        boolean isCountry = ((country != null) && (country.length() > 0));

        if (isLanguage && isCountry) {
            locale = new Locale(language, country);
        } else if (isLanguage) {
            locale = new Locale(language);
        }

        session.setAttribute(Globals.LOCALE_KEY, locale);

        if (page == null) {
            return mapping.findForward("success");
        }
        return new ActionForward(page);
    }
}
