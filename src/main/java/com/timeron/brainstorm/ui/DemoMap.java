package com.timeron.brainstorm.ui;

import com.timeron.brainstorm.model.Boundary;
import com.timeron.brainstorm.model.MindMap;
import com.timeron.brainstorm.model.Relationship;
import com.timeron.brainstorm.model.Summary;
import com.timeron.brainstorm.model.Topic;

import java.util.List;

/** A sample map that shows every feature. */
public final class DemoMap {
    private DemoMap() {
    }

    public static MindMap create() {
        MindMap m = new MindMap();
        m.root.title = "Mission to Mars";
        m.root.sticker = "rocket";

        Topic crew = m.root.addChild(new Topic("Crew"));
        crew.sticker = "astronaut";
        crew.markers.add("priority-1");
        Topic commander = crew.addChild(new Topic("Commander"));
        commander.labels.add("lead");
        Topic pilot = crew.addChild(new Topic("Pilot"));
        Topic engineer = crew.addChild(new Topic("Engineer"));
        engineer.markers.add("symbol-check");
        Topic medic = crew.addChild(new Topic("Medic"));

        Topic ship = m.root.addChild(new Topic("Spacecraft"));
        ship.markers.add("progress-75");
        Topic engines = ship.addChild(new Topic("Ion engines"));
        engines.notes = "Thrust tests scheduled for Q3.\nBackup: chemical boosters.";
        engines.markers.add("flag-orange");
        Topic habitat = ship.addChild(new Topic("Habitat module"));
        habitat.labels.add("life support");
        habitat.labels.add("6 crew");
        ship.addChild(new Topic("Solar arrays")).sticker = "satellite";

        Topic route = m.root.addChild(new Topic("Route"));
        route.markers.add("star-yellow");
        Topic launch = route.addChild(new Topic("Launch window"));
        launch.link = "https://mars.nasa.gov";
        route.addChild(new Topic("Earth orbit"));
        route.addChild(new Topic("Transfer (7 months)"));
        Topic landing = route.addChild(new Topic("Landing"));
        landing.markers.add("symbol-exclaim");

        Topic science = m.root.addChild(new Topic("Science goals"));
        science.sticker = "planet";
        Topic water = science.addChild(new Topic("Search for water"));
        water.markers.add("symbol-question");
        science.addChild(new Topic("Soil samples"));
        science.addChild(new Topic("Atmosphere"));

        Topic risks = m.root.addChild(new Topic("Risks"));
        risks.markers.add("priority-2");
        risks.addChild(new Topic("Radiation")).markers.add("flag-red");
        risks.addChild(new Topic("Dust storms"));

        Topic idea = new Topic("Idea: return trip via Phobos");
        idea.x = -420.0;
        idea.y = -330.0;
        idea.sticker = "moon";
        m.floating.add(idea);

        Summary s = new Summary(List.of(launch.id, landing.id));
        s.topic.title = "≈ 9 months";
        m.summaries.add(s);

        Boundary b = new Boundary(List.of(engines.id, habitat.id));
        b.title = "Critical systems";
        m.boundaries.add(b);

        Relationship r = new Relationship(engineer.id, engines.id);
        r.title = "maintains";
        m.relationships.add(r);
        m.relationships.add(new Relationship(idea.id, landing.id));

        m.repair();
        return m;
    }
}
