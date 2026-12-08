package org.apache.struts.tiles;

import jakarta.servlet.ServletException;

import org.apache.struts.action.ActionServlet;
import org.apache.struts.action.RequestProcessor;
import org.apache.struts.config.ModuleConfig;
import org.apache.struts.spring.StrutsInstanceResolver;

/**
 * Classic WebLogic redeploy workaround: keeps the Tiles processor and
 * reloads the definitions factory when the web application is redeployed.
 */
public class RedeployableActionServlet extends ActionServlet {

    private static final long serialVersionUID = -3277829251603784258L;

    private transient TilesRequestProcessor tileProcessor;

    @Override
    public synchronized RequestProcessor getRequestProcessor(
        ModuleConfig config) throws ServletException {
        if (tileProcessor != null) {
            return tileProcessor;
        }
        org.apache.struts.spring.RequestProcessor processor =
            super.getRequestProcessor(config);
        if (processor instanceof TilesRequestProcessor tiles) {
            tileProcessor = tiles;
        } else {
            TilesRequestProcessor tiles = new TilesRequestProcessor();
            tiles.init(this, config, getServletContext(),
                new StrutsInstanceResolver());
            tileProcessor = tiles;
        }
        DefinitionsFactory factory = tileProcessor.getDefinitionsFactory();
        if (factory != null) {
            try {
                factory.init(factory.getConfig(), getServletContext());
            } catch (DefinitionsFactoryException e) {
                throw new ServletException("Cannot reload Tiles definitions",
                    e);
            }
        }
        return tileProcessor;
    }
}
