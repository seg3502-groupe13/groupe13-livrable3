import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { clubTimeWithOffset, formatClubTime, todayAtClub } from './club-time';
import {
  Certification, Hike, Member, Membership, PersonalInformation, Registration,
  Session, SignUpResult, Trail, TrailUsage, difficulties, emptyProfile, hikeStatuses,
  memberships, registrationStatuses,
} from './models';
import { ProfileFields } from './profile-fields';

type Page = 'hikes' | 'sign-in' | 'register' | 'registrations' | 'profile' | 'create' | 'manage' | 'members' | 'report';

@Component({
  selector: 'app-root',
  imports: [FormsModule, ProfileFields],
  templateUrl: './app.html',
})
export class App {
  private readonly http = inject(HttpClient);
  readonly session = signal<Session | null>(null);
  readonly page = signal<Page>('hikes');
  readonly pending = signal(false);
  readonly notice = signal('');
  readonly error = signal('');
  readonly hikes = signal<Hike[]>([]);
  readonly managedHikes = signal<Hike[]>([]);
  readonly registrations = signal<Registration[]>([]);
  readonly trails = signal<Trail[]>([]);
  readonly personal = signal<PersonalInformation | null>(null);
  readonly members = signal<Member[]>([]);
  readonly currentMember = signal<Member | null>(null);
  readonly report = signal<TrailUsage | null>(null);
  readonly schedulerEnabled = signal(false);

  readonly difficultyOptions = Object.entries(difficulties);
  readonly membershipOptions = Object.entries(memberships);
  readonly difficulties = difficulties;
  readonly memberships = memberships;
  readonly hikeStatuses = hikeStatuses;
  readonly registrationStatuses = registrationStatuses;
  readonly clubTime = formatClubTime;
  readonly today = todayAtClub();

  filters = { trailName: '', date: '', difficulty: '' };
  login = { email: '', password: '' };
  registration = this.emptyAccount();
  newHike = this.emptyHike();
  reportQuery = { trailId: '', start: '', end: '' };
  selectedMemberId = '';
  membership: Membership = 'ACTIVE';
  certification: Certification = this.emptyCertification();
  signupId = '';
  cancelRegistrationId = '';
  cancelHikeId = '';
  cancellationReason = '';

  readonly role = computed(() => {
    const session = this.session();
    if (session?.isAdministrator) return 'Administration';
    if (session?.isOrganizer) return 'Organisation';
    return session ? 'Membre' : '';
  });

  constructor() {
    void this.perform(async () => {
      this.session.set(await firstValueFrom(this.http.get<Session | null>('/api/session')));
      await this.loadHikes();
    });
  }

  go(page: Page): void {
    void this.perform(async () => {
      this.page.set(page);
      this.signupId = '';
      this.cancelRegistrationId = '';
      this.cancelHikeId = '';

      switch (page) {
        case 'hikes': await this.loadHikes(); break;
        case 'registrations': await this.loadRegistrations(); break;
        case 'profile': await this.loadProfile(); break;
        case 'create': await this.loadTrails(); break;
        case 'manage': await this.loadManagedHikes(); break;
        case 'members': await this.loadMembers(); break;
        case 'report':
          this.report.set(null);
          await this.loadTrails();
          break;
      }
    });
  }

  search(): void {
    this.signupId = '';
    void this.perform(() => this.loadHikes());
  }

  signIn(): void {
    void this.perform(async () => {
      await firstValueFrom(this.http.get<Session | null>('/api/session'));
      const session = await firstValueFrom(this.http.post<Session>('/api/session', this.login));
      this.login = { email: '', password: '' };
      this.session.set(session);
      this.page.set('hikes');
      await firstValueFrom(this.http.get<Session | null>('/api/session'));
      this.notice.set('Vous êtes connecté.');
      await this.loadHikes();
    });
  }

  signOut(): void {
    void this.perform(async () => {
      await firstValueFrom(this.http.delete<void>('/api/session'));
      this.clearSession();
      await firstValueFrom(this.http.get<Session | null>('/api/session'));
      this.notice.set('Vous êtes déconnecté.');
      await this.loadHikes();
    });
  }

  register(): void {
    void this.perform(async () => {
      await firstValueFrom(this.http.get<Session | null>('/api/session'));
      const { invitationCode, email, password, dateOfBirth, profile, accepted, legalGuardianName } = this.registration;
      await firstValueFrom(this.http.post<{ id: string }>('/api/hikers/register', {
        invitationCode, email, password, dateOfBirth, profile,
        liabilityWaiver: { accepted, legalGuardianName: legalGuardianName.trim() || null },
      }));
      this.login = { email, password: '' };
      this.registration = this.emptyAccount();
      this.page.set('sign-in');
      this.notice.set('Votre compte a été créé. Vous pouvez vous connecter.');
    });
  }

  get requiresGuardian(): boolean {
    const [year, ...monthAndDay] = this.today.split('-');
    const adultBirthdate = [Number(year) - 18, ...monthAndDay].join('-');
    return this.registration.dateOfBirth > adultBirthdate;
  }

  signUp(hikeId: string): void {
    void this.perform(async () => {
      const result = await firstValueFrom(this.http.post<SignUpResult>(`/api/hikes/${encodeURIComponent(hikeId)}/registrations`, {}));
      this.signupId = '';
      this.notice.set(result.status === 'WAITLISTED'
        ? `Vous êtes en liste d’attente, à la position ${result.waitingListPosition}.`
        : 'Votre inscription est confirmée.');
      await this.loadHikes();
    });
  }

  cancelRegistration(registrationId: string): void {
    void this.perform(async () => {
      await firstValueFrom(this.http.delete<void>(`/api/registrations/${encodeURIComponent(registrationId)}`));
      this.cancelRegistrationId = '';
      this.notice.set('Votre inscription a été annulée.');
      await this.loadRegistrations();
    });
  }

  updateProfile(): void {
    const personal = this.personal();
    if (!personal) return;
    void this.perform(async () => {
      await firstValueFrom(this.http.put<void>('/api/hikers/me', personal.profile));
      this.notice.set('Votre profil a été mis à jour.');
      await this.loadProfile();
    });
  }

  createHike(): void {
    void this.perform(async () => {
      const hike = this.newHike;
      await firstValueFrom(this.http.post<{ id: string }>('/api/hikes', {
        ...hike,
        startsAt: clubTimeWithOffset(hike.startsAt),
        registrationDeadline: clubTimeWithOffset(hike.registrationDeadline),
      }));
      this.newHike = this.emptyHike();
      this.filters = { trailName: '', date: '', difficulty: '' };
      this.page.set('hikes');
      this.notice.set('La randonnée a été créée. Les inscriptions sont ouvertes.');
      await this.loadHikes();
    });
  }

  selectCancellation(hikeId: string): void {
    this.cancelHikeId = hikeId;
    this.cancellationReason = '';
  }

  cancelHike(hikeId: string): void {
    void this.perform(async () => {
      await firstValueFrom(this.http.post<void>(`/api/hikes/${encodeURIComponent(hikeId)}/cancel`, { reason: this.cancellationReason }));
      this.cancelHikeId = '';
      this.notice.set('La randonnée et ses inscriptions ont été annulées.');
      await this.loadManagedHikes();
    });
  }

  triggerScheduler(hikeId: string, action: 'close' | 'reminder'): void {
    void this.perform(async () => {
      await firstValueFrom(this.http.post<void>(`/api/scheduler/${encodeURIComponent(hikeId)}/${action}`, {}));
      this.notice.set(action === 'close' ? 'La fermeture a été déclenchée.' : 'Le traitement des rappels a été déclenché.');
      await this.loadManagedHikes();
    });
  }

  selectMember(id: string): void {
    this.selectedMemberId = id;
    const member = this.members().find(candidate => candidate.id === id) ?? null;
    this.currentMember.set(member);
    if (member) {
      this.membership = member.membershipStatus;
      this.certification = member.organizerCertification ? { ...member.organizerCertification } : this.emptyCertification();
    }
  }

  updateMembership(id: string): void {
    void this.perform(async () => {
      await firstValueFrom(this.http.put<void>(`/api/hikers/${encodeURIComponent(id)}/membership`, { status: this.membership }));
      this.notice.set('Le statut d’adhésion a été mis à jour.');
      await this.loadMembers();
    });
  }

  updateCertification(id: string): void {
    void this.perform(async () => {
      await firstValueFrom(this.http.put<void>(`/api/hikers/${encodeURIComponent(id)}/certification`, this.certification));
      this.notice.set('La certification a été enregistrée.');
      await this.loadMembers();
    });
  }

  generateReport(): void {
    this.report.set(null);
    void this.perform(async () => {
      this.report.set(await firstValueFrom(this.http.get<TrailUsage>('/api/reports/trail-usage', { params: { ...this.reportQuery } })));
    });
  }

  private async loadHikes(): Promise<void> {
    const params = Object.fromEntries(Object.entries(this.filters).filter(([, value]) => value.trim() !== ''));
    const result = await firstValueFrom(this.http.get<{ hikes: Hike[] }>('/api/hikes', { params }));
    this.hikes.set(result.hikes);
  }

  private async loadRegistrations(): Promise<void> {
    this.registrations.set(await firstValueFrom(this.http.get<Registration[]>('/api/registrations/me')));
  }

  private async loadProfile(): Promise<void> {
    this.personal.set(await firstValueFrom(this.http.get<PersonalInformation>('/api/hikers/me')));
  }

  private async loadTrails(): Promise<void> {
    this.trails.set(await firstValueFrom(this.http.get<Trail[]>('/api/trails')));
  }

  private async loadManagedHikes(): Promise<void> {
    const result = await firstValueFrom(this.http.get<{ hikes: Hike[]; schedulerEnabled?: boolean }>('/api/hikes/manage'));
    this.managedHikes.set(result.hikes);
    this.schedulerEnabled.set(result.schedulerEnabled === true);
  }

  private async loadMembers(): Promise<void> {
    this.members.set(await firstValueFrom(this.http.get<Member[]>('/api/hikers')));
    this.selectMember(this.selectedMemberId);
  }

  private clearSession(): void {
    this.session.set(null);
    this.personal.set(null);
    this.registrations.set([]);
    this.members.set([]);
    this.selectMember('');
    this.trails.set([]);
    this.managedHikes.set([]);
    this.report.set(null);
    this.signupId = '';
    this.cancelRegistrationId = '';
    this.cancelHikeId = '';
    this.cancellationReason = '';
    this.newHike = this.emptyHike();
    this.hikes.set([]);
    this.page.set('hikes');
  }

  private async perform(work: () => Promise<void>): Promise<void> {
    if (this.pending()) return;
    this.pending.set(true);
    this.notice.set('');
    this.error.set('');
    try {
      await work();
    } catch (error: unknown) {
      if (error instanceof HttpErrorResponse) {
        if (error.status === 401 && this.session()) this.clearSession();
        this.error.set(error.error?.message || 'Le serveur ne peut pas traiter cette demande.');
      } else {
        this.error.set(error instanceof Error ? error.message : 'Cette demande n’a pas pu être traitée.');
      }
    } finally {
      this.pending.set(false);
    }
  }

  private emptyAccount() {
    return {
      invitationCode: '', email: '', password: '', dateOfBirth: '', profile: emptyProfile(),
      accepted: false, legalGuardianName: '',
    };
  }

  private emptyHike() {
    return {
      title: '', description: '', trailId: '', startsAt: '', registrationDeadline: '',
      expectedDurationMinutes: 60, capacity: 10,
    };
  }

  private emptyCertification(): Certification {
    return { certificateNumber: '', issuedOn: '', expiresOn: '', maximumDifficulty: 'EASY' };
  }
}
