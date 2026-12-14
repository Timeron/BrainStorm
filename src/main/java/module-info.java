module com.timeron.brainstorm {
    requires javafx.controls;
    requires java.desktop;
    requires java.xml;
    requires com.google.gson;

    opens com.timeron.brainstorm.model to com.google.gson;
    opens com.timeron.brainstorm.io to com.google.gson;
    exports com.timeron.brainstorm;
}
