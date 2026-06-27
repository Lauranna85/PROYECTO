import { Injectable } from '@angular/core';
import { firstValueFrom } from 'rxjs';

import { ClassApiService } from './class-api.service';
import {
  ClassEnrollmentResponse,
  ClassSessionSummary,
  CreateClassSessionRequest,
  PendingClassEnrollment
} from './class.models';

@Injectable({ providedIn: 'root' })
export class ClassService {
  constructor(private readonly classApi: ClassApiService) {}

  listClasses(): Promise<ClassSessionSummary[]> {
    return firstValueFrom(this.classApi.listClasses());
  }

  createClassSession(request: CreateClassSessionRequest): Promise<ClassSessionSummary> {
    return firstValueFrom(this.classApi.createClassSession(request));
  }

  enrollInClass(classId: number): Promise<ClassEnrollmentResponse> {
    return firstValueFrom(this.classApi.enrollInClass(classId));
  }

  loadPendingEnrollments(): Promise<PendingClassEnrollment[]> {
    return firstValueFrom(this.classApi.getPendingEnrollments());
  }

  confirmEnrollment(classId: number, enrollmentId: number): Promise<ClassEnrollmentResponse> {
    return firstValueFrom(this.classApi.confirmEnrollment(classId, enrollmentId));
  }

  rejectEnrollment(classId: number, enrollmentId: number): Promise<ClassEnrollmentResponse> {
    return firstValueFrom(this.classApi.rejectEnrollment(classId, enrollmentId));
  }
}
