package dev.vml.es.acm.core.osgi;

import static org.junit.jupiter.api.Assertions.*;

import org.apache.sling.testing.mock.osgi.MockOsgi;
import org.junit.jupiter.api.Test;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

class ServiceOptionalTest {

    private final BundleContext bundleContext = MockOsgi.newBundleContext();

    private final Runnable service = () -> {};

    @Test
    void shouldRegisterNoAdapterWhileServiceIsMissing() {
        ServiceOptional.open(bundleContext, Runnable.class.getName(), String.class, this::adapt);

        assertNull(bundleContext.getServiceReference(String.class));
    }

    @Test
    void shouldRegisterAdapterOfServiceOnceItIsRegistered() {
        ServiceOptional.open(bundleContext, Runnable.class.getName(), String.class, this::adapt);

        bundleContext.registerService(Runnable.class, service, null);

        assertEquals("adapted", adapterRegistered());
    }

    @Test
    void shouldUnregisterAdapterWhenServiceIsUnregistered() {
        ServiceRegistration<Runnable> registration = bundleContext.registerService(Runnable.class, service, null);
        ServiceOptional.open(bundleContext, Runnable.class.getName(), String.class, this::adapt);

        registration.unregister();

        assertNull(bundleContext.getServiceReference(String.class));
    }

    @Test
    void shouldUnregisterAdapterWhenClosed() {
        bundleContext.registerService(Runnable.class, service, null);
        ServiceOptional<String> optional =
                ServiceOptional.open(bundleContext, Runnable.class.getName(), String.class, this::adapt);

        optional.close();

        assertNull(bundleContext.getServiceReference(String.class));
    }

    private String adapt(Object adapted) {
        assertSame(service, adapted);
        return "adapted";
    }

    private String adapterRegistered() {
        return bundleContext.getService(bundleContext.getServiceReference(String.class));
    }
}
