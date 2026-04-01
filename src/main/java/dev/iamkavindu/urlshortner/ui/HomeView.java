package dev.iamkavindu.urlshortner.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.accordion.Accordion;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import dev.iamkavindu.urlshortner.auth.AuthenticatedUser;
import dev.iamkavindu.urlshortner.auth.User;
import dev.iamkavindu.urlshortner.shorturl.DuplicateUrlException;
import dev.iamkavindu.urlshortner.shorturl.ShortCodeCollisionException;
import dev.iamkavindu.urlshortner.shorturl.ShortUrl;
import dev.iamkavindu.urlshortner.shorturl.ShortUrlService;
import jakarta.annotation.security.PermitAll;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Dashboard - Shorten URL")
@PermitAll
public class HomeView extends VerticalLayout {

    private final transient User currentUser;

    public HomeView(
            AuthenticatedUser authenticatedUser,
            ShortUrlService shortUrlService,
            @Value("${app.base-url}") String baseUrl) {

        Optional<User> userOpt = authenticatedUser.get();
        this.currentUser = userOpt.orElse(null);

        setAlignItems(Alignment.CENTER);
        setPadding(true);

        VerticalLayout container = new VerticalLayout();
        container.setMaxWidth("600px");
        container.setAlignItems(Alignment.STRETCH);

        FormLayout formLayout = new FormLayout();

        TextField urlInput = new TextField("Paste original URL here");
        urlInput.setPlaceholder("https://example.com/very/long/url");
        urlInput.setClearButtonVisible(true);
        urlInput.setAutofocus(true);

        Button shortenButton = new Button("Shorten URL");
        shortenButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        formLayout.add(urlInput, shortenButton);
        formLayout.setColspan(urlInput, 2);
        formLayout.setColspan(shortenButton, 2);

        Accordion advancedSettings = new Accordion();
        DatePicker expiryPicker = new DatePicker("Expiry Date (Optional)");
        advancedSettings.add("Advanced Settings", expiryPicker);

        VerticalLayout resultLayout = new VerticalLayout();
        resultLayout.setVisible(false);
        resultLayout.setPadding(false);

        TextField resultField = new TextField("Your Short Link");
        resultField.setReadOnly(true);
        resultField.setWidthFull();

        Button copyButton = new Button(VaadinIcon.COPY.create());
        copyButton.addClickListener(_ -> {
            String code = resultField.getValue();
            UI.getCurrent()
                    .getPage()
                    .executeJs("navigator.clipboard.writeText($0)", code)
                    .then(_ -> {
                        Notification notification = Notification.show("Copied to clipboard!");
                        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    });
        });

        HorizontalLayout resultRow = new HorizontalLayout(resultField, copyButton);
        resultRow.setWidthFull();
        resultRow.setAlignItems(Alignment.BASELINE);

        resultLayout.add(resultRow);

        shortenButton.addClickListener(_ -> {
            if (urlInput.getValue().isBlank()) {
                Notification.show("Please enter a URL").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            if (!isValidUrl(urlInput.getValue())) {
                Notification.show("Please enter a valid http or https URL")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }
            if (currentUser == null) {
                Notification.show("You must be logged in to shorten URLs")
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            try {
                ShortUrl shortUrl =
                        shortUrlService.shorten(urlInput.getValue(), expiryPicker.getValue(), currentUser.id());
                String fullShortLink = baseUrl + "/" + shortUrl.shortCode();
                resultField.setValue(fullShortLink);
                resultLayout.setVisible(true);
                urlInput.clear();
                expiryPicker.clear();
            } catch (DuplicateUrlException ex) {
                Notification n = Notification.show("You already have an active short link for this URL.");
                n.addThemeVariants(NotificationVariant.LUMO_ERROR);
            } catch (ShortCodeCollisionException ex) {
                Notification n = Notification.show("Could not generate a unique short link. Please try again.");
                n.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        container.add(formLayout, advancedSettings, resultLayout);
        add(container);
    }

    private static boolean isValidUrl(String value) {
        try {
            var uri = new URI(value);
            var scheme = uri.getScheme();
            return ("http".equals(scheme) || "https".equals(scheme)) && uri.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
