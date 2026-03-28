package dev.iamkavindu.urlshortner.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import dev.iamkavindu.urlshortner.auth.AuthenticatedUser;
import dev.iamkavindu.urlshortner.auth.User;
import dev.iamkavindu.urlshortner.shorturl.ShortUrl;
import dev.iamkavindu.urlshortner.shorturl.ShortUrlService;
import jakarta.annotation.security.PermitAll;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;

@PermitAll
@Route(value = "my-links", layout = MainLayout.class)
@PageTitle("My Links")
public class MyLinksView extends VerticalLayout {

    private final ShortUrlService shortUrlService;
    private final transient User currentUser;
    private final Grid<ShortUrl> grid;
    private final String baseUrl;

    public MyLinksView(
            AuthenticatedUser authenticatedUser,
            ShortUrlService shortUrlService,
            @Value("${app.base-url}") String baseUrl) {
        this.shortUrlService = shortUrlService;
        this.baseUrl = baseUrl;
        this.currentUser = authenticatedUser.get().orElseThrow();

        setSizeFull();

        grid = new Grid<>(ShortUrl.class, false);
        grid.setSizeFull();

        grid.addComponentColumn(url -> {
                    Anchor anchor = new Anchor(url.originalUrl(), url.originalUrl());
                    anchor.setTarget("_blank");
                    anchor.getStyle()
                            .set("white-space", "nowrap")
                            .set("text-overflow", "ellipsis")
                            .set("overflow", "hidden")
                            .set("display", "block")
                            .set("max-width", "300px");
                    return anchor;
                })
                .setHeader("Original URL")
                .setAutoWidth(true);

        grid.addComponentColumn(url -> {
                    HorizontalLayout layout = new HorizontalLayout();
                    layout.setAlignItems(Alignment.CENTER);

                    String fullLink = baseUrl + "/" + url.shortCode();
                    Anchor anchor = new Anchor(fullLink, url.shortCode());
                    anchor.setTarget("_blank");

                    Button copyBtn = new Button(VaadinIcon.COPY_O.create());
                    copyBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
                    copyBtn.addClickListener(e -> {
                        UI.getCurrent()
                                .getPage()
                                .executeJs("navigator.clipboard.writeText($0)", fullLink)
                                .then(r -> {
                                    Notification.show("Copied!").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                                });
                    });
                    layout.add(anchor, copyBtn);
                    return layout;
                })
                .setHeader("Short Link");

        grid.addColumn(ShortUrl::clickCount).setHeader("Clicks");
        grid.addColumn(ShortUrl::expiresAt).setHeader("Expiry");

        grid.addComponentColumn(url -> {
                    Span badge = new Span(url.status());
                    badge.getElement().getThemeList().add("badge");
                    badge.getElement().getThemeList().add(statusTheme(url.status()));
                    return badge;
                })
                .setHeader("Status");

        grid.addComponentColumn(url -> {
                    HorizontalLayout actions = new HorizontalLayout();

                    Button statsButton = new Button("Stats", VaadinIcon.CHART.create());
                    statsButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
                    statsButton.addClickListener(e -> {
                        UI.getCurrent().navigate(AnalyticsView.class, url.shortCode());
                    });

                    Button deleteButton = new Button(VaadinIcon.TRASH.create());
                    deleteButton.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
                    deleteButton.addClickListener(e -> showDeleteConfirmation(url));

                    actions.add(statsButton, deleteButton);
                    return actions;
                })
                .setHeader("Actions");

        add(grid);
        refreshGrid();
    }

    private void refreshGrid() {
        List<ShortUrl> urls = shortUrlService.findByOwner(currentUser.id());
        grid.setItems(urls);
    }

    private static String statusTheme(String status) {
        return switch (status) {
            case "ACTIVE" -> "success";
            case "EXPIRED" -> "contrast";
            case "DELETED" -> "error";
            default -> "contrast";
        };
    }

    private void showDeleteConfirmation(ShortUrl url) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Delete Short Link");
        dialog.setText("Are you sure you want to delete this short link? This cannot be undone.");
        dialog.setCancelable(true);
        dialog.setConfirmText("Delete");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(e -> {
            shortUrlService.delete(url.id());
            refreshGrid();
            Notification.show("Link deleted").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        });
        dialog.open();
    }
}
