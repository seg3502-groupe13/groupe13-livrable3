import { Component, input } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Profile, skills } from './models';

@Component({
  selector: 'app-profile-fields',
  imports: [FormsModule],
  templateUrl: './profile-fields.html',
})
export class ProfileFields {
  readonly profile = input.required<Profile>();
  readonly skills = Object.entries(skills);
}
