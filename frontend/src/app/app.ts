import { HttpClient } from '@angular/common/http';
import { Component, ElementRef, OnInit, computed, inject, signal, viewChild } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { firstValueFrom } from 'rxjs';

interface FoyerFields {
  nomFoyer: string;
  capaciteFoyer: number;
}

interface Foyer extends FoyerFields {
  idFoyer: number;
}

@Component({
  selector: 'app-root',
  imports: [ReactiveFormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  private readonly http = inject(HttpClient);
  private readonly api = '/tpFoyer17/api/foyers';
  private readonly nameInput = viewChild<ElementRef<HTMLInputElement>>('foyerName');
  private readonly confirmation = viewChild.required<ElementRef<HTMLDialogElement>>('confirmation');

  protected readonly foyers = signal<Foyer[]>([]);
  protected readonly search = signal('');
  protected readonly loading = signal(true);
  protected readonly listError = signal(false);
  protected readonly busy = signal(false);
  protected readonly notice = signal('');
  protected readonly editor = signal<Foyer | 'new' | null>(null);
  protected readonly deleteTarget = signal<Foyer | null>(null);
  protected readonly actionError = signal('');
  protected readonly numberFormat = new Intl.NumberFormat('fr-FR');

  protected readonly form = new FormGroup({
    nomFoyer: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(255)],
    }),
    capaciteFoyer: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(1),
    ]),
  });

  protected readonly visibleFoyers = computed(() => {
    const query = this.search().trim().toLocaleLowerCase('fr');
    return this.foyers().filter((foyer) =>
      (foyer.nomFoyer ?? '').toLocaleLowerCase('fr').includes(query),
    );
  });

  ngOnInit(): void {
    void this.load();
  }

  protected async load(): Promise<void> {
    this.loading.set(true);
    this.listError.set(false);
    try {
      const foyers = await firstValueFrom(this.http.get<Foyer[]>(this.api + '/getAll'));
      this.foyers.set([...foyers].sort((a, b) => a.idFoyer - b.idFoyer));
    } catch {
      this.listError.set(true);
    } finally {
      this.loading.set(false);
    }
  }

  protected openEditor(foyer?: Foyer): void {
    this.notice.set('');
    this.actionError.set('');
    this.form.reset({
      nomFoyer: foyer?.nomFoyer ?? '',
      capaciteFoyer: foyer?.capaciteFoyer ?? null,
    });
    this.editor.set(foyer ?? 'new');
    requestAnimationFrame(() => this.nameInput()?.nativeElement.focus());
  }

  protected closeEditor(): void {
    if (this.busy()) return;
    this.editor.set(null);
    this.actionError.set('');
  }

  protected async save(): Promise<void> {
    const current = this.editor();
    if (!current || this.busy()) return;

    const fields = this.form.getRawValue();
    const name = fields.nomFoyer.trim();
    const capacity = fields.capaciteFoyer;
    if (this.form.invalid || !name || capacity === null || !Number.isSafeInteger(capacity)) {
      this.form.markAllAsTouched();
      if (!name) this.form.controls.nomFoyer.setErrors({ required: true });
      if (capacity !== null && !Number.isSafeInteger(capacity)) {
        this.form.controls.capaciteFoyer.setErrors({ integer: true });
      }
      return;
    }

    this.actionError.set('');
    this.busy.set(true);
    const payload: FoyerFields = { nomFoyer: name, capaciteFoyer: capacity };
    try {
      if (current === 'new') {
        const created = await firstValueFrom(this.http.post<Foyer>(this.api + '/add', payload));
        this.foyers.update((items) => [...items, created]);
        this.search.set('');
        this.notice.set('Foyer ajouté.');
      } else {
        const updated = await firstValueFrom(
          this.http.put<Foyer>(this.api + '/update', { ...payload, idFoyer: current.idFoyer }),
        );
        this.foyers.update((items) =>
          items.map((item) => item.idFoyer === updated.idFoyer ? updated : item),
        );
        this.notice.set('Modifications enregistrées.');
      }
      this.editor.set(null);
    } catch {
      this.actionError.set('Impossible d’enregistrer le foyer. Réessaie.');
    } finally {
      this.busy.set(false);
    }
  }

  protected askToDelete(foyer: Foyer): void {
    this.notice.set('');
    this.actionError.set('');
    this.deleteTarget.set(foyer);
    this.confirmation().nativeElement.showModal();
  }

  protected closeConfirmation(): void {
    if (!this.busy()) this.confirmation().nativeElement.close();
  }

  protected resetConfirmation(): void {
    this.deleteTarget.set(null);
    this.actionError.set('');
  }

  protected async deleteFoyer(): Promise<void> {
    const foyer = this.deleteTarget();
    if (!foyer || this.busy()) return;
    this.actionError.set('');
    this.busy.set(true);
    try {
      await firstValueFrom(this.http.delete<void>(this.api + '/delete/' + foyer.idFoyer));
      this.foyers.update((items) => items.filter((item) => item.idFoyer !== foyer.idFoyer));
      this.confirmation().nativeElement.close();
      this.notice.set('Foyer supprimé.');
    } catch {
      this.actionError.set('Impossible de supprimer ce foyer. Réessaie.');
    } finally {
      this.busy.set(false);
    }
  }
}
