package com.gabriel.emplms.serviceimpl;

import com.gabriel.emplms.entity.EmployeeData;
import com.gabriel.emplms.model.Employee;
import com.gabriel.emplms.repository.EmployeeDataRepository;
import com.gabriel.emplms.transform.TransformEmployeeServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.Date;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmployeeServiceImplTest {
    @Test void updateKeepsCreationDateAndSavesDetails() {
        EmployeeServiceImpl service = new EmployeeServiceImpl();
        service.employeeDataRepository = mock(EmployeeDataRepository.class);
        service.tansformerEmployeeService = new TransformEmployeeServiceImpl();
        EmployeeData stored = new EmployeeData(); stored.setId(7); Date created = new Date(1000); stored.setCreated(created);
        when(service.employeeDataRepository.findById(7)).thenReturn(Optional.of(stored));
        when(service.employeeDataRepository.save(any(EmployeeData.class))).thenAnswer(i -> i.getArgument(0));
        Employee input = new Employee(); input.setId(7); input.setName("Alex"); input.setPosition("Developer"); input.setEmail("alex@example.com"); input.setDescription("Team"); input.setImageUrl("https://example.com/a.jpg");
        Employee result = service.update(input);
        assertEquals(created, stored.getCreated());
        assertEquals("Developer", result.getPosition());
        assertEquals("alex@example.com", result.getEmail());
        assertEquals("Team", result.getDescription());
        assertEquals("https://example.com/a.jpg", result.getImageUrl());
    }
    @Test void updateMissingEmployeeDoesNotCreateOne() {
        EmployeeServiceImpl service = new EmployeeServiceImpl(); service.employeeDataRepository = mock(EmployeeDataRepository.class);
        Employee input = new Employee(); input.setId(99);
        assertThrows(ResponseStatusException.class, () -> service.update(input));
        verify(service.employeeDataRepository, never()).save(any());
    }
}
