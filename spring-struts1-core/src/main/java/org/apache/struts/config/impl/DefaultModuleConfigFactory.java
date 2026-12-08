package org.apache.struts.config.impl;

import java.io.Serializable;

import org.apache.struts.config.ModuleConfig;
import org.apache.struts.config.ModuleConfigFactory;

/**
 * A factory for creating {@link ModuleConfig} instances
 * ({@link ModuleConfigImpl}).
 *
 * <p>Ported from weblegacy/struts1 1.5.x
 * (org.apache.struts.config.impl.DefaultModuleConfigFactory).</p>
 */
public class DefaultModuleConfigFactory extends ModuleConfigFactory
    implements Serializable {

    private static final long serialVersionUID = 1227835615838585786L;

    @Override
    public ModuleConfig createModuleConfig(String prefix) {
        return new ModuleConfigImpl(prefix);
    }
}
