package dev.iamkavindu.urlshortner.analytics;

import static dev.iamkavindu.urlshortner.jooq.Tables.CLICK_EVENT;

import dev.iamkavindu.urlshortner.jooq.tables.records.ClickEventRecord;
import java.util.List;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

@Repository
class ClickRepository {

    private final DSLContext dsl;

    ClickRepository(DSLContext dsl) {
        this.dsl = dsl;
    }

    void record(String shortCode, String referrer, String userAgent) {
        dsl.insertInto(CLICK_EVENT)
                .set(CLICK_EVENT.SHORT_CODE, shortCode)
                .set(CLICK_EVENT.REFERRER, referrer)
                .set(CLICK_EVENT.USER_AGENT, userAgent)
                .execute();
    }

    List<ClickEvent> findByShortCode(String shortCode) {
        return dsl.selectFrom(CLICK_EVENT)
                .where(CLICK_EVENT.SHORT_CODE.eq(shortCode))
                .orderBy(CLICK_EVENT.CLICKED_AT.desc())
                .fetch(ClickRepository::toClickEvent);
    }

    int countByShortCode(String shortCode) {
        return dsl.fetchCount(dsl.selectFrom(CLICK_EVENT).where(CLICK_EVENT.SHORT_CODE.eq(shortCode)));
    }

    private static ClickEvent toClickEvent(ClickEventRecord r) {
        return new ClickEvent(r.getId(), r.getShortCode(), r.getClickedAt(), r.getReferrer(), r.getUserAgent());
    }
}
