package dev.iamkavindu.urlshortner.ui;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import dev.iamkavindu.urlshortner.auth.MagicLinkService;

@Route("login")
@PageTitle("Sign In")
@AnonymousAllowed
public class LoginView extends VerticalLayout {

    public LoginView(MagicLinkService magicLinkService) {
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        setSizeFull();

        H2 header = new H2("Sign In");
        Paragraph description = new Paragraph("Enter your email to receive a sign-in link.");

        EmailField emailField = new EmailField("Email address");
        emailField.setWidth("300px");
        emailField.setRequiredIndicatorVisible(true);

        Button submitButton = new Button("Send Magic Link");
        submitButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        submitButton.setWidth("300px");

        submitButton.addClickListener(event -> {
            if (emailField.isEmpty() || emailField.isInvalid()) {
                Notification.show("Please enter a valid email address.", 3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            magicLinkService.requestLink(emailField.getValue());

            submitButton.setEnabled(false);
            emailField.setEnabled(false);

            Notification notification =
                    Notification.show("Check your email for the magic link!", 5000, Notification.Position.TOP_CENTER);
            notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });

        add(header, description, emailField, submitButton);
    }
}
