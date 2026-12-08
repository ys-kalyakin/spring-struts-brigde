package org.apache.struts.spring;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.context.NoSuchMessageException;

/**
 * A Spring {@link MessageSource} that resolves the application source first
 * and the Struts bundle second. The application source stays primary; the
 * Struts keys remain reachable without replacing Boot's message source.
 */
public class StrutsMessageSource implements MessageSource {

    private final MessageSource applicationSource;

    private final MessageSource strutsSource;

    public StrutsMessageSource(MessageSource applicationSource,
        MessageSource strutsSource) {
        this.applicationSource = applicationSource;
        this.strutsSource = strutsSource;
    }

    @Override
    public String getMessage(String code, Object[] args, String defaultMessage,
        Locale locale) {
        try {
            return getMessage(code, args, locale);
        } catch (NoSuchMessageException e) {
            return defaultMessage;
        }
    }

    @Override
    public String getMessage(String code, Object[] args, Locale locale)
        throws NoSuchMessageException {
        if (applicationSource != null) {
            try {
                return applicationSource.getMessage(code, args, locale);
            } catch (NoSuchMessageException e) {
                // Fall through to the Struts bundle.
            }
        }
        return strutsSource.getMessage(code, args, locale);
    }

    @Override
    public String getMessage(MessageSourceResolvable resolvable, Locale locale)
        throws NoSuchMessageException {
        if (applicationSource != null) {
            try {
                return applicationSource.getMessage(resolvable, locale);
            } catch (NoSuchMessageException e) {
                // Fall through to the Struts bundle.
            }
        }
        return strutsSource.getMessage(resolvable, locale);
    }
}
