package run.halo.plugin.pdfexport;

import org.springframework.stereotype.Component;
import run.halo.app.plugin.BasePlugin;
import run.halo.app.plugin.PluginContext;

/**
 * Plugin lifecycle.
 */
@Component
public class PdfExportPlugin extends BasePlugin {

    public PdfExportPlugin(PluginContext pluginContext) {
        super(pluginContext);
    }

    @Override
    public void start() {
        System.out.println("PDF Export plugin started.");
    }

    @Override
    public void stop() {
        System.out.println("PDF Export plugin stopped.");
    }
}
