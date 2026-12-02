package es.udc.paproject.backend.rest.dtos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pruebas de unidad (caja negra) de BillboardSessionDto: constructores y getters/setters.
 */
public class BillboardSessionDtoTest {

    @Test
    public void constructorStoresAllFields() {
        assertThat(new BillboardSessionDto(3L, "2030-05-10T18:30"))
            .extracting(BillboardSessionDto::getId, BillboardSessionDto::getDate)
            .containsExactly(3L, "2030-05-10T18:30");
    }

    @Test
    public void emptyConstructorLeavesFieldsEmpty() {
        assertThat(new BillboardSessionDto()).hasAllNullFieldsOrProperties();
    }

    @Test
    public void setIdUpdatesId() {
        BillboardSessionDto dto = new BillboardSessionDto();
        dto.setId(3L);

        assertEquals(3L, dto.getId());
    }

    @Test
    public void setDateUpdatesDate() {
        BillboardSessionDto dto = new BillboardSessionDto();
        dto.setDate("2030-05-10T18:30");

        assertEquals("2030-05-10T18:30", dto.getDate());
    }

}
