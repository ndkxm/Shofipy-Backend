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

import com.ecommerce.project.dto.PublisherDTO;
import com.ecommerce.project.dto.PublisherResponse;
import com.ecommerce.project.entity.Publisher;
import com.ecommerce.project.exception.APIException;
import com.ecommerce.project.exception.ResourceNotFoundException;
import com.ecommerce.project.repository.PublisherRepository;
import com.ecommerce.project.service.CloudinaryService;
import com.ecommerce.project.service.PublisherService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PublisherServiceImp implements PublisherService {

    private final ModelMapper modelMapper;

    private final PublisherRepository publisherRepository;

    private final CloudinaryService cloudinaryService;

    @Override
    @Cacheable(value = "publishers", key = "#pageNumber + '-' + #pageSize + '-' + #sortBy + '-' + #sortOrder")
    public PublisherResponse getAllPublisher(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder) {
        Sort sortInfo = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sortInfo);
        Page<Publisher> publisherPage = publisherRepository.findAll(pageable);

        List<Publisher> publishers = publisherPage.getContent();
        if (publishers.isEmpty()) {
            throw new APIException("No Publisher found");
        }
        List<PublisherDTO> publisherDTOS = publishers.stream()
                .map(publisher -> modelMapper.map(publisher, PublisherDTO.class)).toList();
        PublisherResponse publisherResponse = new PublisherResponse();

        publisherResponse.setContent(publisherDTOS);
        publisherResponse.setPageNumber(pageNumber);
        publisherResponse.setPageSize(pageSize);
        publisherResponse.setTotalPages(publisherPage.getTotalPages());
        publisherResponse.setTotalElements(publisherPage.getTotalElements());
        publisherResponse.setLastPage(publisherPage.isLast());

        return publisherResponse;
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "publishers", key = "'all'")
    public PublisherDTO createPublisher(PublisherDTO publisherDTO) {
        if(publisherRepository.findByPublisherName(publisherDTO.getPublisherName()) != null){
            throw new APIException("This publisher already existed!");
        }
        Publisher publisher = modelMapper.map(publisherDTO, Publisher.class);
        Publisher saved = publisherRepository.save(publisher);
        return modelMapper.map(saved, PublisherDTO.class);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "publishers", key = "'all'")
    public PublisherDTO updatePublisher(Long publisherId, PublisherDTO publisherDTO) {
        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new ResourceNotFoundException("Publisher", "publisherId", publisherId));
        publisher.setPublisherName(publisherDTO.getPublisherName());
        if (publisherDTO.getImage() != null && !publisherDTO.getImage().isBlank()) {
            publisher.setImage(publisherDTO.getImage());
        }
        Publisher saved = publisherRepository.save(publisher);
        return modelMapper.map(saved, PublisherDTO.class);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "publishers", key = "'all'")
    public String deletePublisher(Long publisherId) {
        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new ResourceNotFoundException("Publisher", "publisherId", publisherId));
        publisherRepository.delete(publisher);
        return "Delete PublisherId: " + publisherId + " Successfully";
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(value = "publishers", key = "'all'")
    public PublisherDTO uploadPublisherImage(Long publisherId, MultipartFile file) {
        Publisher publisher = publisherRepository.findById(publisherId)
                .orElseThrow(() -> new ResourceNotFoundException("Publisher", "publisherId", publisherId));
        String imageUrl = cloudinaryService.upload(file);
        publisher.setImage(imageUrl);
        publisherRepository.save(publisher);
        return modelMapper.map(publisher, PublisherDTO.class);
    }

}
