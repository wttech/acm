package dev.vml.es.acm.core.osgi;

import java.util.function.Function;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

/** Registers an adapter while a service of an API missing on some AEM flavours exists; see AGENTS.md. */
public class ServiceOptional<T> implements ServiceTrackerCustomizer<Object, ServiceRegistration<T>> {

    private final BundleContext bundleContext;

    private final Class<T> adapterType;

    private final Function<Object, T> adapterFactory;

    private final ServiceTracker<Object, ServiceRegistration<T>> tracker;

    private ServiceOptional(
            BundleContext bundleContext,
            String serviceClassName,
            Class<T> adapterType,
            Function<Object, T> adapterFactory) {
        this.bundleContext = bundleContext;
        this.adapterType = adapterType;
        this.adapterFactory = adapterFactory;
        this.tracker = new ServiceTracker<>(bundleContext, serviceClassName, this);
    }

    /** Pass the factory as a lambda: a constructor reference loads the adapter, and the missing API, at once. */
    public static <T> ServiceOptional<T> open(
            BundleContext bundleContext,
            String serviceClassName,
            Class<T> adapterType,
            Function<Object, T> adapterFactory) {
        ServiceOptional<T> optional =
                new ServiceOptional<>(bundleContext, serviceClassName, adapterType, adapterFactory);
        optional.tracker.open();
        return optional;
    }

    public void close() {
        tracker.close();
    }

    @Override
    public ServiceRegistration<T> addingService(ServiceReference<Object> reference) {
        Object service = bundleContext.getService(reference);
        if (service == null) {
            return null;
        }
        return bundleContext.registerService(adapterType, adapterFactory.apply(service), null);
    }

    @Override
    public void modifiedService(ServiceReference<Object> reference, ServiceRegistration<T> registration) {
        // the adapter wraps the same service object
    }

    @Override
    public void removedService(ServiceReference<Object> reference, ServiceRegistration<T> registration) {
        registration.unregister();
        bundleContext.ungetService(reference);
    }
}
