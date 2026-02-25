module com.calendarfx.app {
    requires transitive javafx.graphics;
    requires java.logging;
    requires fr.brouillard.oss.cssfx;
    requires javafx.controls;
    requires com.calendarfx.view;
    requires atlantafx.base;
    requires org.scenicview.scenicview;
    requires org.json;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fontawesome;
    requires org.controlsfx.controls;

    exports com.calendarfx.app;
    opens com.calendarfx.app;
}