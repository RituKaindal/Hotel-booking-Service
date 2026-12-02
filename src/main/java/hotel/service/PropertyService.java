package hotel.service;

import hotel.dto.OwnerRequest;
import hotel.dto.PropertyRequest;
import hotel.dto.RoomRequest;
import hotel.model.Owner;
import hotel.model.Property;
import hotel.model.RoomType;
import hotel.repository.OwnerRepository;
import hotel.repository.PropertyRepository;
import hotel.util.IdGenerator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class PropertyService {

    private final OwnerRepository ownerRepository;
    private final PropertyRepository propertyRepository;

    public PropertyService(OwnerRepository ownerRepository, PropertyRepository propertyRepository) {
        this.ownerRepository = ownerRepository;
        this.propertyRepository = propertyRepository;
    }

    // Keep the ID check and save together within this instance.
    public synchronized Owner addOwner(OwnerRequest request) {
        String ownerId = IdGenerator.generate(ownerRepository::existsById);
        Owner owner = new Owner(ownerId, request.getName());
        return ownerRepository.save(owner);
    }

    public synchronized Property addProperty(PropertyRequest request) {
        // An owner must exist before registering a property.
        ownerRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new NoSuchElementException("Owner not found"));
        // Each room type should have a single inventory count per property.
        Set<String> types = new HashSet<>();
        List<RoomType> rooms = new ArrayList<>();
        for (RoomRequest roomRequest : request.getRooms()) {
            // Treat deluxe and DELUXE as the same room type.
            String type = roomRequest.getType().trim().toUpperCase(Locale.ROOT);
            if (!types.add(type)) {
                throw new IllegalArgumentException("Duplicate room type");
            }
            rooms.add(new RoomType(type, roomRequest.getCapacity(),
                    roomRequest.getCount(), roomRequest.getPrice()));
        }
        String propertyId = IdGenerator.generate(propertyRepository::existsById);
        Property property = new Property(propertyId, request.getOwnerId(), request.getName(),
                request.getCity(), request.getLocality(), request.getStars(), request.getAmenities(), rooms);
        return propertyRepository.save(property);
    }
}
