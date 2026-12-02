package es.udc.paproject.backend.model.services;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BlockTest {

    // Partición equivalente: dos bloques con el mismo contenido y bandera son iguales
    @Test
    public void equalsReturnsTrueForEqualBlocks() {
        Block<String> first = new Block<>(List.of("item"), true);
        Block<String> second = new Block<>(List.of("item"), true);

        assertTrue(first.equals(second));
    }

    // Partición equivalente: un bloque es igual a sí mismo
    @Test
    public void equalsReturnsTrueForSameBlock() {
        Block<String> block = new Block<>(List.of("item"), true);

        assertTrue(block.equals(block));
    }

    // Partición equivalente: bloques iguales tienen el mismo hashCode
    @Test
    public void equalBlocksHaveSameHashCode() {
        Block<String> first = new Block<>(List.of("item"), true);
        Block<String> second = new Block<>(List.of("item"), true);

        assertEquals(first.hashCode(), second.hashCode());
    }

    // Valor frontera: bloques iguales con lista null tienen el mismo hashCode
    @Test
    public void equalBlocksWithNullItemsHaveSameHashCode() {
        Block<String> first = new Block<>(null, false);
        Block<String> second = new Block<>(null, false);

        assertEquals(first.hashCode(), second.hashCode());
    }

    // Partición equivalente: distinto contenido implica bloques distintos
    @Test
    public void equalsReturnsFalseForDifferentItems() {
        Block<String> first = new Block<>(List.of("first"), false);
        Block<String> second = new Block<>(List.of("second"), false);

        assertFalse(first.equals(second));
    }

    // Valor frontera: listas null iguales hacen que los bloques sean iguales
    @Test
    public void equalsReturnsTrueForNullItems() {
        Block<String> first = new Block<>(null, false);
        Block<String> second = new Block<>(null, false);

        assertTrue(first.equals(second));
    }

    // Valor frontera: una lista null y una lista no null hacen distintos los bloques
    @Test
    public void equalsReturnsFalseWhenOnlyOneItemsListIsNull() {
        Block<String> first = new Block<>(null, false);
        Block<String> second = new Block<>(List.of("item"), false);

        assertFalse(first.equals(second));
    }

    // Partición equivalente: distinta bandera implica bloques distintos
    @Test
    public void equalsReturnsFalseForDifferentExistMoreItems() {
        Block<String> first = new Block<>(List.of("item"), false);
        Block<String> second = new Block<>(List.of("item"), true);

        assertFalse(first.equals(second));
    }

    // Valor frontera: null no es igual a un bloque
    @Test
    public void equalsReturnsFalseForNull() {
        Block<String> block = new Block<>(List.of("item"), false);

        assertFalse(block.equals(null));
    }

    // Partición equivalente: un objeto de otra clase no es igual a un bloque
    @Test
    public void equalsReturnsFalseForDifferentClass() {
        Block<String> block = new Block<>(List.of("item"), false);

        assertFalse(block.equals("not a block"));
    }

    // Derivado de SpotBugs (EI_EXPOSE_REP2 en el constructor de Block): Block no tiene setters y define equals/hashCode,
    // así que debería ser inmutable. Partición: se modifica la lista original después de crear el bloque.
    // FALLA: el constructor guarda la referencia a la lista recibida, de modo que el bloque cambia desde fuera
    // (y con él su hashCode, lo que rompe su uso en colecciones)
    @Test
    public void blockIsNotModifiedWhenOriginalListChanges() {
        List<String> items = new ArrayList<>(List.of("item"));
        Block<String> block = new Block<>(items, false);

        items.add("otro");

        assertEquals(List.of("item"), block.getItems());
    }

    // Derivado de PIT (mutantes supervivientes en Block.hashCode: "replaced int return with 0", "negated conditional"
    // y cambios aritméticos): solo se comprobaba que bloques iguales tienen el mismo hashCode, algo que también
    // cumple un hashCode constante. Partición: bloques que solo difieren en existMoreItems -> hashCode distinto
    @Test
    public void blocksWithDifferentFlagHaveDifferentHashCode() {
        Block<String> first = new Block<>(List.of("item"), true);
        Block<String> second = new Block<>(List.of("item"), false);

        assertNotEquals(first.hashCode(), second.hashCode());
    }

    // Derivado de PIT (ídem). Partición: bloques que solo difieren en los elementos -> hashCode distinto
    @Test
    public void blocksWithDifferentItemsHaveDifferentHashCode() {
        Block<String> first = new Block<>(List.of("first"), false);
        Block<String> second = new Block<>(List.of("second"), false);

        assertNotEquals(first.hashCode(), second.hashCode());
    }

}
