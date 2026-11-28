package com.primehaven.property.service;

import com.primehaven.property.controller.PropertyRequest;
import com.primehaven.property.exception.ResourceNotFoundException;
import com.primehaven.property.model.Property;
import com.primehaven.property.repository.PropertyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PropertyService Unit Tests")
class PropertyServiceUnitTest {

    @Mock
    private PropertyRepository propertyRepository;

    @InjectMocks
    private PropertyService propertyService;

    @Test
    @DisplayName("defaults property status to AVAILABLE when blank and normalizes explicit status")
    void shouldDefaultAndNormalizeStatus() {
        when(propertyRepository.save(any(Property.class))).thenAnswer(inv -> inv.getArgument(0));

        Property defaulted = propertyService.addProperty(
                new PropertyRequest("Sea View Villa", "3 BHK", "Goa", 9500000.0, null));
        Property sold = propertyService.addProperty(
                new PropertyRequest("City Flat", "2 BHK", "Hyderabad", 5500000.0, "sold"));

        assertThat(defaulted.getStatus()).isEqualTo("AVAILABLE");
        assertThat(defaulted.isAvailable()).isTrue();
        assertThat(sold.getStatus()).isEqualTo("SOLD");
        assertThat(sold.isAvailable()).isFalse();
    }

    @Test
    @DisplayName("updates partial fields and throws ResourceNotFoundException when ID is missing")
    void shouldUpdateAndHandleMissingId() {
        Property existing = new Property("Old Title", "Desc", "Pune", 4000000.0, "AVAILABLE");
        existing.setPropertyId(1L);
        when(propertyRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(propertyRepository.save(any(Property.class))).thenAnswer(inv -> inv.getArgument(0));
        when(propertyRepository.findById(999L)).thenReturn(Optional.empty());

        Property updated = propertyService.updateProperty(
                1L, new PropertyRequest("New Title", null, "Mumbai", 4500000.0, "pending"));

        assertThat(updated.getTitle()).isEqualTo("New Title");
        assertThat(updated.getLocation()).isEqualTo("Mumbai");
        assertThat(updated.getStatus()).isEqualTo("PENDING");
        verify(propertyRepository).save(existing);

        assertThatThrownBy(() -> propertyService.getPropertyById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
