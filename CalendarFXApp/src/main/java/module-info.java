module com.calendarfx.app {
    requires transitive javafx.graphics;
    requires fr.brouillard.oss.cssfx;
    requires javafx.controls;
    requires com.calendarfx.view;
    requires atlantafx.base;
    requires org.scenicview.scenicview;
    requires com.google.gson;
    requires java.logging;

    exports com.calendarfx.app;
    exports com.calendarfx.app.persistence;

    opens com.calendarfx.app.persistence to com.google.gson;
}