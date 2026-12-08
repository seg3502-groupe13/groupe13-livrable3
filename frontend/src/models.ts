export const difficulties = {
  EASY: 'Facile',
  MODERATE: 'Modérée',
  HARD: 'Difficile',
  VERY_HARD: 'Très difficile',
} as const;
export type Difficulty = keyof typeof difficulties;

export const skills = {
  BEGINNER: 'Débutant',
  INTERMEDIATE: 'Intermédiaire',
  ADVANCED: 'Avancé',
  EXPERT: 'Expert',
} as const;
type Skill = keyof typeof skills;

export const memberships = {
  ACTIVE: 'Active',
  EXPIRED: 'Expirée',
  SUSPENDED: 'Suspendue',
} as const;
export type Membership = keyof typeof memberships;

export const hikeStatuses = {
  OPEN: 'Ouverte',
  FULL: 'Complète',
  CLOSED: 'Fermée',
  CANCELLED: 'Annulée',
  COMPLETED: 'Terminée',
} as const;

export const registrationStatuses = {
  CONFIRMED: 'Confirmée',
  WAITLISTED: 'En liste d’attente',
  CANCELLED: 'Annulée',
} as const;

export interface Session {
  accountId: string;
  isAdministrator: boolean;
  isOrganizer: boolean;
  isHiker: boolean;
}

export interface Profile {
  firstName: string;
  lastName: string;
  phone: string;
  address: { street: string; city: string; province: string; postalCode: string; country: string };
  emergencyContact: { name: string; phone: string };
  skillLevel: Skill;
}

export interface Certification {
  certificateNumber: string;
  issuedOn: string;
  expiresOn: string;
  maximumDifficulty: Difficulty;
}

export interface Member {
  id: string;
  name: string;
  membershipStatus: Membership;
  organizerCertification: Certification | null;
}

export type PersonalInformation = Omit<Member, 'name'> & {
  email: string;
  dateOfBirth: string;
  profile: Profile;
};

export interface Trail {
  id: string;
  name: string;
  difficulty: Difficulty;
  meetingPoint: string;
}

export interface Hike {
  hikeId: string;
  title: string;
  description: string;
  trailId: string;
  trailName: string;
  difficulty: Difficulty;
  startsAt: string;
  expectedDurationMinutes: number;
  registrationDeadline: string;
  capacity: number;
  remainingPlaces: number;
  status: keyof typeof hikeStatuses;
  organizerDisplayName: string;
  startingPoint: string;
  matchesMySkill: boolean | null;
}

export interface SignUpResult {
  registrationId: string;
  status: keyof typeof registrationStatuses;
  waitingListPosition: number | null;
}

export interface Registration extends SignUpResult {
  hikeId: string;
  hikeTitle: string;
  canCancel: boolean;
}

export interface TrailUsage {
  hikes: number;
  participants: number;
  cancelledHikes: number;
}

export function emptyProfile(): Profile {
  return {
    firstName: '', lastName: '', phone: '',
    address: { street: '', city: '', province: '', postalCode: '', country: 'Canada' },
    emergencyContact: { name: '', phone: '' },
    skillLevel: 'BEGINNER',
  };
}
