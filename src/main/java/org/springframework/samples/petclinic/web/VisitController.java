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

import java.time.LocalDate;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.samples.petclinic.model.Pet;
import org.springframework.samples.petclinic.model.Visit;
import org.springframework.samples.petclinic.service.ClinicService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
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
@RequestMapping("/owners/{ownerId}/pets/{petId}/visits")
public class VisitController {

    private static final String VISIT_FORM = "pets/createOrUpdateVisitForm";
    private final ClinicService clinicService;

    public VisitController(ClinicService clinicService) {
        this.clinicService = clinicService;
    }

    @InitBinder("visit")
    public void setAllowedFields(WebDataBinder dataBinder) {
        dataBinder.setAllowedFields("date", "description");
    }

    @ModelAttribute("pet")
    public Pet loadPet(@PathVariable("ownerId") int ownerId, @PathVariable("petId") int petId) {
        Pet pet = this.clinicService.findPetById(petId);
        if (pet == null || pet.getOwner().getId() != ownerId) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return pet;
    }

    @GetMapping("/new")
    public String initNewVisitForm(Model model) {
        Visit visit = new Visit();
        visit.setDate(LocalDate.now());
        model.addAttribute("visit", visit);
        return VISIT_FORM;
    }

    @PostMapping("/new")
    public String processNewVisitForm(@Valid Visit visit, BindingResult result,
            @ModelAttribute(value = "pet", binding = false) Pet pet) {
        if (result.hasErrors()) {
            return VISIT_FORM;
        }
        visit.setPet(pet);
        this.clinicService.saveVisit(visit);
        return "redirect:/owners/{ownerId}";
    }

    @GetMapping
    public String showVisits(@ModelAttribute(value = "pet", binding = false) Pet pet, Model model) {
        model.addAttribute("visits", pet.getVisits());
        return "pets/visitList";
    }

}
