package de.cadoculus.ocxviewer.views;

import org.junit.jupiter.api.Test;
import org.ocx_schema.v3x.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionConfigurationTableTest {

    private static final ObjectFactory FACTORY = new ObjectFactory();

    private static ConnectedBracketRef bracket(String localRef) {
        var ref = new ConnectedBracketRef();
        ref.setLocalRef(localRef);
        return ref;
    }

    private static WebStiffenerRefT webStiffener() {
        var ref = new WebStiffenerRefT();
        ref.setGUIDRef("web");
        return ref;
    }

    private static List<String> types(List<ConnectionConfigurationTable.Reference> references) {
        return references.stream().map(ConnectionConfigurationTable.Reference::type).toList();
    }

    @Test
    void noTypeOnlyPlate() {
        var configuration = FACTORY.createConnectionConfiguration();
        configuration.setId("c1");
        configuration.setPlateRef(new PlateRef());

        var row = ConnectionConfigurationTable.row(configuration);

        assertEquals("c1", row.id());
        assertEquals("", row.name());
        assertEquals("", row.type());
        assertEquals("", row.position());
        assertTrue(row.brackets().isEmpty());
        assertTrue(row.webStiffeners().isEmpty());
        assertEquals(List.of("Plate"), types(row.connected()));
    }

    @Test
    void singleAndDoubleBracket() {
        var single = FACTORY.createSingleBracket();
        single.setConnectedBracketRef(bracket("b1"));
        var configuration = FACTORY.createConnectionConfiguration();
        configuration.setSingleBracket(single);
        var row = ConnectionConfigurationTable.row(configuration);
        assertEquals("Single Bracket", row.type());
        assertEquals(1, row.brackets().size());

        var both = FACTORY.createDoubleBracket();
        // the reference does not resolve, it is kept so the table can name it
        both.getConnectedBracketReves().add(bracket("b1"));
        both.getConnectedBracketReves().add(bracket("missing"));
        configuration = FACTORY.createConnectionConfiguration();
        configuration.setDoubleBracket(both);
        row = ConnectionConfigurationTable.row(configuration);
        assertEquals("Double Bracket", row.type());
        assertEquals(List.of("b1", "missing"), row.brackets().stream().map(r -> r.ref().getLocalRef()).toList());
    }

    @Test
    void webStiffenerWithAndWithoutBrackets() {
        var web = FACTORY.createWebStiffener();
        web.setWebStiffenerRef(webStiffener());
        var configuration = FACTORY.createConnectionConfiguration();
        configuration.setWebStiffener(web);
        var row = ConnectionConfigurationTable.row(configuration);
        assertEquals("Web Stiffener", row.type());
        assertEquals(1, row.webStiffeners().size());
        assertTrue(row.brackets().isEmpty());

        var withSingle = FACTORY.createWebStiffenerWithSingleBracket();
        withSingle.setConnectedBracketRef(bracket("b1"));
        withSingle.setWebStiffenerRef(webStiffener());
        configuration = FACTORY.createConnectionConfiguration();
        configuration.setWebStiffenerWithSingleBracket(withSingle);
        row = ConnectionConfigurationTable.row(configuration);
        assertEquals("Web Stiffener with Single Bracket", row.type());
        assertEquals(1, row.brackets().size());
        assertEquals(1, row.webStiffeners().size());

        var withDouble = FACTORY.createWebStiffenerWithDoubleBracket();
        withDouble.getConnectedBracketReves().add(bracket("b1"));
        withDouble.getConnectedBracketReves().add(bracket("b2"));
        withDouble.setWebStiffenerRef(webStiffener());
        configuration = FACTORY.createConnectionConfiguration();
        configuration.setWebStiffenerWithDoubleBracket(withDouble);
        row = ConnectionConfigurationTable.row(configuration);
        assertEquals("Web Stiffener with Double Bracket", row.type());
        assertEquals(2, row.brackets().size());
        assertEquals(1, row.webStiffeners().size());
    }
}
