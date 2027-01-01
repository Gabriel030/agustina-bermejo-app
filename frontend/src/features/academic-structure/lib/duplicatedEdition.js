const toDraftSlot = (slot) => ({
  classroomId: slot.classroomId,
  dayOfWeek: slot.dayOfWeek,
  startTime: slot.startTime.slice(0, 5),
  endTime: slot.endTime.slice(0, 5),
});

export function duplicatedEdition({ cycle, sections, assignmentsBySection, subjects }) {
  const preceptorIds = [...new Set(sections.flatMap((section) => (section.preceptors ?? []).map((p) => p.personId)))];
  const drafts = Object.fromEntries(
    sections.flatMap((section) => {
      const subject = subjects.find((candidate) => candidate.name === section.subjectName);
      if (!subject) return [];
      const lead = (assignmentsBySection[section.id] ?? []).find((assignment) => assignment.role === 'LEAD');
      return [[subject.id, { instructorId: lead?.instructorId, slots: (section.slots ?? []).map(toDraftSlot) }]];
    }),
  );
  return {
    values: {
      name: sections[0]?.name ?? '',
      teachingMode: cycle.teachingMode ?? null,
      capacity: cycle.capacity ?? null,
      preceptorIds: preceptorIds.length ? preceptorIds : null,
    },
    drafts,
  };
}
