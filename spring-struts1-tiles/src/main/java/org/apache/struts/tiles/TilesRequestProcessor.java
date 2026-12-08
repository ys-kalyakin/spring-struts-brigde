package org.apache.struts.tiles;

import jakarta.servlet.ServletContext;

import org.apache.struts.action.ActionServlet;
import org.apache.struts.action.RequestProcessor;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.spring.StrutsInstanceResolver;

/**
 * Classic Tiles request processor. The engine's request pipeline already
 * resolves Tiles definitions through the registered
 * {@link TilesDefinitionForwardResolver}; this type preserves the classic
 * public class and exposes the definitions factory.
 */
public class TilesRequestProcessor extends RequestProcessor {

    private static final long serialVersionUID = -6522610348048179731L;

    protected DefinitionsFactory definitionsFactory;

    @Override
    public void init(ActionServlet servlet, ModuleConfig moduleConfig,
        ServletContext servletContext,
        StrutsInstanceResolver instanceResolver) {
        super.init(servlet, moduleConfig, servletContext, instanceResolver);
        if (TilesUtil.getTilesUtil() instanceof TilesUtilStrutsImpl impl) {
            definitionsFactory = impl.getDefinitionsFactory(servletContext,
                moduleConfig);
        }
    }

    public DefinitionsFactory getDefinitionsFactory() {
        return definitionsFactory;
    }
}
