package dev.iamkavindu.urlshortner.infrastructure;

import com.vaadin.flow.server.ServiceInitEvent;
import dev.iamkavindu.urlshortner.ui.CustomErrorHandler;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class VaadinServiceConfig {

    @EventListener
    public void onServiceInit(ServiceInitEvent event) {
        event.getSource()
                .addSessionInitListener(initEvent -> initEvent.getSession().setErrorHandler(new CustomErrorHandler()));
    }
}
