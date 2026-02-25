module com.calendarfx.app {
    requires transitive javafx.graphics;
    requires fr.brouillard.oss.cssfx;
    requires javafx.controls;
    requires com.calendarfx.view;
    requires atlantafx.base;
    requires org.scenicview.scenicview;
    requires com.google.gson;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fontawesome;
    requires java.logging;

    exports com.calendarfx.app;
    exports com.calendarfx.app.persistence;
    exports com.calendarfx.app.view;

    opens com.calendarfx.app.persistence to com.google.gson;
    opens impl.com.calendarfx.app.view to javafx.graphics;
}