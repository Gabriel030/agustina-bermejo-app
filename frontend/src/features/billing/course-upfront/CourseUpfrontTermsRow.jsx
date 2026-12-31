import { Card } from '@/components/Card';
import { Checkbox } from '@/components/ui/checkbox';
import { Label } from '@/components/ui/label';

export function CourseUpfrontTermsRow({ terms, checked, onCheckedChange }) {
  return (
    <Card className="flex items-start gap-2 p-5">
      <Checkbox id="course-upfront-terms" checked={checked} onCheckedChange={(value) => onCheckedChange(value === true)} />
      <Label htmlFor="course-upfront-terms" className="text-size-13 font-normal leading-snug text-ink-soft">
        {terms.text}
      </Label>
    </Card>
  );
}
