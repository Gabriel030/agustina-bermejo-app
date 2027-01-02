import { isCustomStaffRoleBase } from '@/lib/appPaths';

export const ROLE_ACTIONS = {
  openCourse: { permission: 'academicstructure.manage_offering_cycle', systemRoles: ['director', 'preceptor', 'subdirector'] },
  managePreceptors: { permission: 'academicstructure.manage_preceptor_assignments', systemRoles: ['administrativo', 'director', 'subdirector'] },
  recordTeacherAttendance: { permission: 'attendance.record_teacher', systemRoles: ['preceptor'] },
  editProgramSheet: { permission: 'academicstructure.manage_programs', systemRoles: ['director'] },
  openSubjectProgram: { permission: 'academicstructure.manage_subjects', systemRoles: ['administrativo', 'director', 'subdirector'] },
  openSubjectRules: { permission: 'evaluation.read_evaluation_settings', systemRoles: ['director', 'subdirector'] },
  changeGradeCircuit: { permission: 'evaluation.authorize_grade_publication', systemRoles: ['director', 'subdirector'] },
  issueExamCertificates: { permission: 'certificate.exam_issue_batch', systemRoles: ['administrativo', 'director', 'docente', 'subdirector'] },
  requestCertificateException: { permission: 'certificate.exceptions_request', systemRoles: ['administrativo'] },
  decideCertificateException: { permission: 'certificate.exceptions_approve', systemRoles: ['director'] },
  openApplicantFinances: { permission: 'billing.read_student_billing', systemRoles: ['administrativo', 'subdirector'] },
  openStudentRecord: { permission: 'identity.read_students', systemRoles: ['administrativo', 'director', 'preceptor', 'subdirector'] },
  openStudentBillingTrail: { permission: 'billing.read_student_billing', systemRoles: ['administrativo', 'director', 'subdirector'] },
  openStaffRecord: { permission: 'identity.read_staff', systemRoles: ['administrativo', 'director', 'subdirector'] },
};

export function canDoAction(action, roleBase, permissionCodes) {
  const { permission, systemRoles } = ROLE_ACTIONS[action];
  if (!permissionCodes?.has(permission)) return false;
  return isCustomStaffRoleBase(roleBase) || systemRoles.includes(roleBase);
}
