package com.primehaven.property.service;

import com.primehaven.property.controller.PropertyRequest;
import com.primehaven.property.exception.ResourceNotFoundException;
import com.primehaven.property.model.Property;
import com.primehaven.property.repository.PropertyRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PropertyService {

    private final PropertyRepository propertyRepository;

    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    public Property addProperty(PropertyRequest request) {
        Property property = new Property();
        property.setTitle(request.getTitle());
        property.setDescription(request.getDescription());
        property.setLocation(request.getLocation());
        property.setPrice(request.getPrice());
        property.setStatus(request.getStatus() != null && !request.getStatus().isBlank()
                ? request.getStatus().toUpperCase()
                : "AVAILABLE");

        return propertyRepository.save(property);
    }

    public List<Property> getAllProperties() {
        return propertyRepository.findAll();
    }

    public Property getPropertyById(Long id) {
        return propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Property with ID " + id + " not found"));
    }

    public Property updateProperty(Long id, PropertyRequest request) {
        Property existing = getPropertyById(id);

        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            existing.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            existing.setDescription(request.getDescription());
        }
        if (request.getLocation() != null && !request.getLocation().isBlank()) {
            existing.setLocation(request.getLocation());
        }
        if (request.getPrice() > 0) {
            existing.setPrice(request.getPrice());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            existing.setStatus(request.getStatus().toUpperCase());
        }

        return propertyRepository.save(existing);
    }

    public void deleteProperty(Long id) {
        Property existing = getPropertyById(id);
        propertyRepository.delete(existing);
    }
}
