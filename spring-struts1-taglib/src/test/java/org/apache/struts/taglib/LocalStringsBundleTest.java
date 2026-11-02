package org.apache.struts.taglib;

import org.junit.jupiter.api.Test;

import org.apache.struts.util.MessageResources;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * The tag libraries resolve their error messages from four
 * {@code LocalStrings} bundles (taglib, bean, logic, html). Nothing in the
 * main sources loads these bundles by a literal path that a grep can find
 * (the html bundle is addressed through {@code Constants.Package}), so a
 * missing file would only surface as null messages on error paths in
 * production. These tests pin every bundle to a key the tag classes
 * actually look up.
 */
class LocalStringsBundleTest {

    @Test
    void taglibBundleResolvesKeysUsedByTagUtils() {
        MessageResources messages =
            MessageResources.getMessageResources("org.apache.struts.taglib.LocalStrings");
        assertNotNull(messages.getMessage("write.io"));
        assertNotEquals("write.io", messages.getMessage("write.io"));
    }

    @Test
    void beanBundleResolvesKeysUsedByBeanTags() {
        MessageResources messages =
            MessageResources.getMessageResources("org.apache.struts.taglib.bean.LocalStrings");
        assertNotNull(messages.getMessage("cookie.get"));
    }

    @Test
    void logicBundleResolvesKeysUsedByLogicTags() {
        MessageResources messages =
            MessageResources.getMessageResources("org.apache.struts.taglib.logic.LocalStrings");
        assertNotNull(messages.getMessage("logic.bean"));
    }

    @Test
    void htmlBundleResolvesKeysUsedByHtmlTags() {
        MessageResources messages =
            MessageResources.getMessageResources("org.apache.struts.taglib.html.LocalStrings");
        assertNotNull(messages.getMessage("formTag.mapping"));
    }
}
