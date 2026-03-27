package dev.iamkavindu.urlshortner.ui;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.theme.lumo.LumoUtility;
import dev.iamkavindu.urlshortner.analytics.ClickEvent;
import dev.iamkavindu.urlshortner.analytics.ClickService;
import dev.iamkavindu.urlshortner.auth.AuthenticatedUser;
import jakarta.annotation.security.PermitAll;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Route(value = "analytics", layout = MainLayout.class)
@PageTitle("Analytics")
@PermitAll
public class AnalyticsView extends VerticalLayout implements HasUrlParameter<String> {

    private final ClickService clickService;
    private final H2 totalClicksHeader;
    private final Grid<ClickEvent> eventGrid;

    public AnalyticsView(AuthenticatedUser authenticatedUser, ClickService clickService) {
        this.clickService = clickService;

        authenticatedUser.get().orElseThrow(); // Ensure user is logged in

        setSizeFull();

        totalClicksHeader = new H2("Total Clicks: 0");

        VerticalLayout kpiCard = new VerticalLayout(new Span("Link Performance"), totalClicksHeader);
        kpiCard.addClassNames(
                LumoUtility.Background.BASE,
                LumoUtility.BorderRadius.MEDIUM,
                LumoUtility.BoxShadow.SMALL,
                LumoUtility.Padding.LARGE);
        kpiCard.setWidth(null);

        HorizontalLayout headerSection = new HorizontalLayout(kpiCard);
        headerSection.setWidthFull();

        eventGrid = new Grid<>(ClickEvent.class, false);
        eventGrid.setSizeFull();

        eventGrid
                .addColumn(e -> e.timestamp().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                .setHeader("Time")
                .setSortable(true);

        eventGrid.addColumn(ClickEvent::referrer).setHeader("Referrer");
        eventGrid.addColumn(ClickEvent::userAgent).setHeader("Browser/OS/UserAgent");

        add(headerSection, eventGrid);
    }

    @Override
    public void setParameter(BeforeEvent event, String shortCode) {
        int totalClicks = clickService.getTotalClicks(shortCode);
        totalClicksHeader.setText("Total Clicks: " + totalClicks);

        List<ClickEvent> events = clickService.findEventsForShortCode(shortCode);
        eventGrid.setItems(events);
    }
}
