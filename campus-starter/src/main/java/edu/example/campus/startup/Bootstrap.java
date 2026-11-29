package edu.example.campus.startup;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import java.util.logging.Logger;

/** Calls the start-up data setup once, when the application is started. */
@ApplicationScoped
public class Bootstrap {
    private static final Logger LOG = Logger.getLogger(Bootstrap.class.getName());

    @Inject
    private SeedService seedService;

    void onStart(@Observes @Initialized(ApplicationScoped.class) Object event) {
        try {
            seedService.seed();
        } catch (RuntimeException ex) {
            LOG.severe("Start-up data setup failed: " + ex);
            throw ex;
        }
    }
}
