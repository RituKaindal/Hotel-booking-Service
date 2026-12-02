package hotel;

import hotel.dto.OwnerRequest;
import hotel.dto.PropertyRequest;
import hotel.dto.RoomRequest;
import hotel.model.Owner;
import hotel.model.Property;
import hotel.repository.PropertyRepository;
import hotel.service.PropertyService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PropertyServiceTest {
    @Autowired
    PropertyRepository properties;
    @Autowired
    PropertyService service;

    @BeforeEach
    void clear() {
        properties.deleteAll();
    }

    private PropertyRequest request(String ownerId, String name, List<RoomRequest> rooms) {
        return new PropertyRequest(ownerId, name, "Bangalore", "Whitefield", 4, Set.of("wifi"), rooms);
    }

    @Test
    void shouldAllowMultiplePropertiesPerOwner() {
        Owner owner = service.addOwner(new OwnerRequest("Sun Hotels"));
        List<RoomRequest> rooms = List.of(new RoomRequest("deluxe", 2, 1, BigDecimal.TEN));
        service.addProperty(request(owner.getId(), "Hotel One", rooms));
        service.addProperty(request(owner.getId(), "Hotel Two", rooms));
        assertEquals(2, properties.findAll().size());
        // Both properties should retain the same owner reference.
        for (Property property : properties.findAll()) {
            assertEquals(owner.getId(), property.getOwnerId());
        }
    }

    @Test
    void shouldRejectDuplicateRoomTypes() {
        Owner owner = service.addOwner(new OwnerRequest("Sun Hotels"));
        List<RoomRequest> rooms = List.of(new RoomRequest("deluxe", 2, 1, BigDecimal.TEN),
                new RoomRequest("DELUXE", 2, 1, BigDecimal.TEN));
        assertThrows(IllegalArgumentException.class, () -> service.addProperty(request(owner.getId(),
                "Hotel", rooms)));
        assertTrue(properties.findAll().isEmpty());
    }
}
