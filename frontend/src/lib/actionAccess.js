export const ROLE_ACTIONS = {
  openCourse: { permission: 'academicstructure.manage_offering_cycle', held: ['administrativo'] },
  managePreceptors: { permission: 'academicstructure.manage_preceptor_assignments', held: [] },
  recordTeacherAttendance: { permission: 'attendance.record_teacher', held: ['director', 'subdirector'] },
  editProgramSheet: { permission: 'academicstructure.manage_programs', held: ['administrativo', 'subdirector'] },
  openSubjectProgram: { permission: 'academicstructure.manage_subjects', held: [] },
  openSubjectRules: { permission: 'evaluation.read_evaluation_settings', held: ['administrativo'] },
  changeGradeCircuit: { permission: 'evaluation.authorize_grade_publication', held: [] },
  issueExamCertificates: { permission: 'certificate.exam_issue_batch', held: [] },
  requestCertificateException: { permission: 'certificate.exceptions_request', held: ['director', 'subdirector'] },
  decideCertificateException: { permission: 'certificate.exceptions_approve', held: ['subdirector'] },
  openApplicantFinances: { permission: 'billing.read_student_billing', held: ['director'] },
  openStudentRecord: { permission: 'identity.read_students', held: [] },
  openStudentBillingTrail: { permission: 'billing.read_student_billing', held: [] },
  openStaffRecord: { permission: 'identity.read_staff', held: [] },
};

export function canDoAction(action, roleBase, permissionCodes) {
  const { permission, held } = ROLE_ACTIONS[action];
  return (permissionCodes?.has(permission) ?? false) && !held.includes(roleBase);
}
