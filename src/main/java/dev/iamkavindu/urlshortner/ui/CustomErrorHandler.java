package dev.iamkavindu.urlshortner.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.Notification.Position;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.server.ErrorEvent;
import com.vaadin.flow.server.ErrorHandler;
import com.vaadin.flow.server.ErrorHandlerUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CustomErrorHandler implements ErrorHandler {

    private static final Logger logger = LoggerFactory.getLogger(CustomErrorHandler.class);

    @Override
    public void error(ErrorEvent event) {
        boolean redirected = ErrorHandlerUtil.handleErrorByRedirectingToErrorView(event.getThrowable());
        if (!redirected) {
            logger.error("Unhandled exception in Vaadin UI", event.getThrowable());
            UI current = UI.getCurrent();
            if (current != null) {
                current.access(() -> {
                    Notification notification =
                            Notification.show("Something went wrong. Please try again or contact support.");
                    notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
                    notification.setPosition(Position.MIDDLE);
                    notification.setDuration(5000);
                });
            }
        }
    }
}
