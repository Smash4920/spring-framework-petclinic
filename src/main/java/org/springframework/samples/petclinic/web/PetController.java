/*
 * Copyright 2002-2022 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.web;

import java.util.Collection;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.samples.petclinic.model.Owner;
import org.springframework.samples.petclinic.model.Pet;
import org.springframework.samples.petclinic.model.PetType;
import org.springframework.samples.petclinic.service.ClinicService;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 */
@Controller
@RequestMapping("/owners/{ownerId}")
public class PetController {

    private static final String PET_FORM = "pets/createOrUpdatePetForm";
    private final ClinicService clinicService;

    public PetController(ClinicService clinicService) {
        this.clinicService = clinicService;
    }

    @ModelAttribute("types")
    public Collection<PetType> populatePetTypes() {
        return this.clinicService.findPetTypes();
    }

    @ModelAttribute("owner")
    public Owner findOwner(@PathVariable("ownerId") int ownerId) {
        Owner owner = this.clinicService.findOwnerById(ownerId);
        if (owner == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return owner;
    }

    @ModelAttribute("pet")
    public Pet findPet(@PathVariable(name = "petId", required = false) Integer petId,
            @ModelAttribute(value = "owner", binding = false) Owner owner) {
        if (petId == null) {
            return new Pet();
        }
        return owner.getPets().stream()
            .filter(pet -> petId.equals(pet.getId()))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @InitBinder("pet")
    public void initPetBinder(WebDataBinder dataBinder) {
        dataBinder.setAllowedFields("name", "birthDate", "type");
        dataBinder.setValidator(new PetValidator());
    }

    @GetMapping({"/pets/new", "/pets/{petId}/edit"})
    public String showForm() {
        return PET_FORM;
    }

    @PostMapping({"/pets/new", "/pets/{petId}/edit"})
    public String processForm(@Valid @ModelAttribute("pet") Pet pet, BindingResult result,
            @ModelAttribute(value = "owner", binding = false) Owner owner) {
        if (pet.isNew() && StringUtils.hasLength(pet.getName()) && owner.getPet(pet.getName(), true) != null) {
            result.rejectValue("name", "duplicate", "already exists");
        }
        if (result.hasErrors()) {
            return PET_FORM;
        }

        if (pet.isNew()) {
            owner.addPet(pet);
        }
        this.clinicService.savePet(pet);
        return "redirect:/owners/{ownerId}";
    }

}
