package dev.iamkavindu.urlshortner.ui;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.theme.lumo.LumoUtility;
import dev.iamkavindu.urlshortner.auth.AuthenticatedUser;
import dev.iamkavindu.urlshortner.auth.User;
import jakarta.annotation.security.PermitAll;
import java.util.Optional;

@PermitAll
public class MainLayout extends AppLayout {

    private final transient AuthenticatedUser authenticatedUser;

    public MainLayout(AuthenticatedUser authenticatedUser) {
        this.authenticatedUser = authenticatedUser;

        H1 title = new H1("URL Shortener");
        title.getStyle().set("font-size", "var(--lumo-font-size-l)").set("margin", "0");

        DrawerToggle toggle = new DrawerToggle();

        HorizontalLayout header = new HorizontalLayout(toggle, title);
        header.setDefaultVerticalComponentAlignment(FlexComponent.Alignment.CENTER);
        header.setWidthFull();
        header.addClassNames(LumoUtility.Padding.Vertical.NONE, LumoUtility.Padding.Horizontal.MEDIUM);

        addToNavbar(header);

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Dashboard", HomeView.class, VaadinIcon.HOME.create()));
        nav.addItem(new SideNavItem("My Links", MyLinksView.class, VaadinIcon.LINK.create()));

        Scroller scroller = new Scroller(nav);
        scroller.setClassName(LumoUtility.Padding.SMALL);

        addToDrawer(scroller, createFooter());
    }

    private VerticalLayout createFooter() {
        VerticalLayout footer = new VerticalLayout();
        footer.setPadding(true);

        Optional<User> maybeUser = authenticatedUser.get();
        if (maybeUser.isPresent()) {
            User user = maybeUser.get();
            Avatar avatar = new Avatar(user.email());
            avatar.setClassName(LumoUtility.Margin.Bottom.SMALL);

            Button logoutButton = new Button("Log out", VaadinIcon.SIGN_OUT.create());
            logoutButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            logoutButton.addClickListener(e -> {
                authenticatedUser.logout();
                getUI().ifPresent(ui -> ui.navigate(LoginView.class));
            });

            footer.add(avatar, logoutButton);
        } else {
            Button loginButton = new Button("Log in", e -> getUI().ifPresent(ui -> ui.navigate(LoginView.class)));
            footer.add(loginButton);
        }

        return footer;
    }
}
