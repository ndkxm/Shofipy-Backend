package com.ecommerce.project.service.impl;

import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ecommerce.project.dto.DeveloperDTO;
import com.ecommerce.project.dto.DeveloperResponse;
import com.ecommerce.project.entity.Developer;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.repository.DeveloperRepository;
import com.ecommerce.project.service.CloudinaryService;
import com.ecommerce.project.service.DeveloperService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DeveloperServiceImp implements DeveloperService {

    private final DeveloperRepository developerRepository;

    private final ModelMapper modelMapper;

    private final CloudinaryService cloudinaryService;

    @Override
    @Cacheable(value = "developers", key = "#pageNumber + '-' + #pageSize + '-' + #sortBy + '-' + #sortOrder")
    public DeveloperResponse getAllDeveloper(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Page<Developer> developerPage = developerRepository.findAll(pageable);

        List<Developer> developers = developerPage.getContent();
        if (developers.isEmpty()) {
            throw new APIException("No Developer found");
        }
        List<DeveloperDTO> developerDTOs = developers.stream()
                .map(developer -> modelMapper.map(developer, DeveloperDTO.class)).toList();
        DeveloperResponse developerResponse = new DeveloperResponse();

        developerResponse.setContent(developerDTOs);
        developerResponse.setPageNumber(pageNumber);
        developerResponse.setPageSize(pageSize);
        developerResponse.setTotalPages(developerPage.getTotalPages());
        developerResponse.setTotalElements(developerPage.getTotalElements());
        developerResponse.setLastPage(developerPage.isLast());

        return developerResponse;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "developers", key = "'all'")
    public DeveloperDTO createDeveloper(DeveloperDTO developerDTO) {
        if (developerRepository.findByDeveloperName(developerDTO.getDeveloperName()) != null) {
            throw new APIException("This developer already existed!");
        }
        Developer developer = modelMapper.map(developerDTO, Developer.class);
        Developer saved = developerRepository.save(developer);
        return modelMapper.map(saved, DeveloperDTO.class);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "developers", key = "'all'")
    public DeveloperDTO updateDeveloper(Long developerId, DeveloperDTO developerDTO) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "developerId", developerId));
        developer.setDeveloperName(developerDTO.getDeveloperName());
        if (developerDTO.getImage() != null && !developerDTO.getImage().isBlank()) {
            developer.setImage(developerDTO.getImage());
        }
        Developer saved = developerRepository.save(developer);
        return modelMapper.map(saved, DeveloperDTO.class);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "developers", key = "'all'")
    public String deleteDeveloper(Long developerId) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "developerId", developerId));
        developerRepository.delete(developer);
        return "Delete DeveloperId: " + developerId + " Successfully";
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "developers", key = "'all'")
    public DeveloperDTO uploadDeveloperImage(Long developerId, MultipartFile file) {
        Developer developer = developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "developerId", developerId));
        String imageUrl = cloudinaryService.upload(file);
        developer.setImage(imageUrl);
        developerRepository.save(developer);
        return modelMapper.map(developer, DeveloperDTO.class);
    }

}
