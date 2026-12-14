package com.mokxa.joget.custommessage;

import org.osgi.framework.BundleActivator;
import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

import java.util.ArrayList;
import java.util.Collection;

public class Activator implements BundleActivator {

    public static final String VERSION = "2.0.0";
    static final String MESSAGES = "messages/custommessage";

    protected Collection<ServiceRegistration> registrationList;

    @Override
    public void start(BundleContext context) {
        registrationList = new ArrayList<>();
        registrationList.add(context.registerService(CustomMessageField.class.getName(), new CustomMessageField(), null));
        registrationList.add(context.registerService(CustomMessageMenu.class.getName(), new CustomMessageMenu(), null));
        registrationList.add(context.registerService(CustomMessageFormatter.class.getName(), new CustomMessageFormatter(), null));
        registrationList.add(context.registerService(CustomMessageBanner.class.getName(), new CustomMessageBanner(), null));
    }

    @Override
    public void stop(BundleContext context) {
        for (ServiceRegistration registration : registrationList) {
            registration.unregister();
        }
    }
}
