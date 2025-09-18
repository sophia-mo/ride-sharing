import React, { useState, useCallback, useMemo } from 'react';
import {
  Box,
  VStack,
  HStack,
  Text,
  Button,
  SegmentGroup,
} from '@chakra-ui/react';
import './AvailabilityGrid.css';

const AvailabilityGrid = ({ onAvailabilityChange }) => {
  const [timeFormat, setTimeFormat] = useState('24h'); // '12h' or '24h'
  const [selectedCells, setSelectedCells] = useState(new Set());
  const [isDragging, setIsDragging] = useState(false);
  const [dragStart, setDragStart] = useState(null);
  const [dragEnd, setDragEnd] = useState(null);
  const [isAdding, setIsAdding] = useState(true); // Whether we're adding or removing cells

  const daysOfWeek = useMemo(() =>
    ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'],
    []
  );

  // Generate time slots (15-minute increments from 6:00 AM to 11:45 PM) - memoized for performance
  const timeSlots = useMemo(() => {
    const slots = [];
    for (let hour = 6; hour < 24; hour++) {
      for (let minute = 0; minute < 60; minute += 15) {
        const time24 = `${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}`;

        let time12;
        if (timeFormat === '12h') {
          const hour12 = hour === 0 ? 12 : hour > 12 ? hour - 12 : hour;
          const ampm = hour < 12 ? 'AM' : 'PM';
          time12 = `${hour12}:${minute.toString().padStart(2, '0')} ${ampm}`;
        }

        slots.push({
          time24,
          time12,
          display: timeFormat === '12h' ? time12 : time24
        });
      }
    }
    return slots;
  }, [timeFormat]);

  const getCellId = useCallback((dayIndex, timeIndex) => `${dayIndex}-${timeIndex}`, []);

  // Calculate rectangle selection area
  const getRectangleSelection = useCallback((start, end) => {
    if (!start || !end) return new Set();

    const minDay = Math.min(start.dayIndex, end.dayIndex);
    const maxDay = Math.max(start.dayIndex, end.dayIndex);
    const minTime = Math.min(start.timeIndex, end.timeIndex);
    const maxTime = Math.max(start.timeIndex, end.timeIndex);

    const cells = new Set();
    for (let day = minDay; day <= maxDay; day++) {
      for (let time = minTime; time <= maxTime; time++) {
        cells.add(getCellId(day, time));
      }
    }
    return cells;
  }, [getCellId]);

  // Get preview cells during drag
  const previewCells = useMemo(() => {
    if (!isDragging || !dragStart) return new Set();

    // If dragEnd is null, use dragStart for single-cell preview
    const endPosition = dragEnd || dragStart;
    return getRectangleSelection(dragStart, endPosition);
  }, [isDragging, dragStart, dragEnd, getRectangleSelection]);

  const handleMouseDown = useCallback((dayIndex, timeIndex) => {
    const position = { dayIndex, timeIndex };
    const cellId = getCellId(dayIndex, timeIndex);

    setIsDragging(true);
    setDragStart(position);
    setDragEnd(position); // Immediately set dragEnd to show single-cell preview
    setIsAdding(!selectedCells.has(cellId)); // If cell is selected, we'll be removing
  }, [selectedCells, getCellId]);

  const handleMouseEnter = useCallback((dayIndex, timeIndex) => {
    if (!isDragging) return;
    setDragEnd({ dayIndex, timeIndex });
  }, [isDragging]);

  const handleMouseUp = useCallback(() => {
    if (!isDragging || !dragStart || !dragEnd) return;

    const rectangleCells = getRectangleSelection(dragStart, dragEnd);
    const newSelected = new Set(selectedCells);

    rectangleCells.forEach(cellId => {
      if (isAdding) {
        newSelected.add(cellId);
      } else {
        newSelected.delete(cellId);
      }
    });

    setSelectedCells(newSelected);
    setIsDragging(false);
    setDragStart(null);
    setDragEnd(null);

    // Convert selected cells to availability format
    const availability = Array.from(newSelected).map(cellId => {
      const [dayIndex, timeIndex] = cellId.split('-').map(Number);
      return {
        day: daysOfWeek[dayIndex],
        time: timeSlots[timeIndex].time24
      };
    });

    if (onAvailabilityChange) {
      onAvailabilityChange(availability);
    }
  }, [isDragging, dragStart, dragEnd, getRectangleSelection, selectedCells, isAdding, daysOfWeek, timeSlots, onAvailabilityChange]);

  const clearAll = useCallback(() => {
    setSelectedCells(new Set());
    if (onAvailabilityChange) {
      onAvailabilityChange([]);
    }
  }, [onAvailabilityChange]);

  const selectAll = useCallback(() => {
    const allCells = new Set();
    daysOfWeek.forEach((_, dayIndex) => {
      timeSlots.forEach((_, timeIndex) => {
        allCells.add(getCellId(dayIndex, timeIndex));
      });
    });
    setSelectedCells(allCells);

    const availability = Array.from(allCells).map(cellId => {
      const [dayIndex, timeIndex] = cellId.split('-').map(Number);
      return {
        day: daysOfWeek[dayIndex],
        time: timeSlots[timeIndex].time24
      };
    });

    if (onAvailabilityChange) {
      onAvailabilityChange(availability);
    }
  }, [daysOfWeek, timeSlots, getCellId, onAvailabilityChange]);

  return (
    <VStack spacing={4} align="stretch">
      {/* Controls */}
      <HStack justify="space-between" flexWrap="wrap">
        <HStack spacing={4}>
          <Text fontSize="lg" fontWeight="semibold">
            Availability Grid
          </Text>
          <SegmentGroup.Root value={timeFormat} onValueChange={(e) => setTimeFormat(e.value)}>
            <SegmentGroup.Indicator />
            <SegmentGroup.Items items={["24h", "12h"]} />
          </SegmentGroup.Root>
        </HStack>
        <HStack spacing={2}>
          <Button size="sm" variant="outline" onClick={clearAll}>
            Clear All
          </Button>
          <Button size="sm" variant="outline" onClick={selectAll}>
            Select All
          </Button>
        </HStack>
      </HStack>

      {/* Instructions */}
      <Text fontSize="sm" color="gray.600">
        Click and drag to select your available times. Green cells indicate when you're available.
      </Text>

      {/* Grid Container */}
      <div className="availability-grid-container">
        <div>
          {/* Header Row */}
          <div className="availability-grid-header">
            <div className="availability-grid-header-time">
              Time
            </div>
            {daysOfWeek.map((day) => (
              <div
                key={day}
                className="availability-grid-header-cell"
              >
                {day.slice(0, 3)}
              </div>
            ))}
          </div>

          {/* Time Rows */}
          {timeSlots.map((timeSlot, timeIndex) => (
            <div
              key={timeIndex}
              className="availability-grid-row"
            >
              {/* Time Label */}
              <div className="availability-grid-time-label">
                {timeSlot.display}
              </div>

              {/* Day Cells */}
              {daysOfWeek.map((_, dayIndex) => {
                const cellId = getCellId(dayIndex, timeIndex);
                const isSelected = selectedCells.has(cellId);
                const isPreview = previewCells.has(cellId);

                // Determine CSS class based on state
                let cellClass = "availability-grid-cell";

                if (isDragging) {
                  cellClass += " dragging";
                  if (isPreview) {
                    // Show preview color for the drag rectangle
                    cellClass += isAdding ? " availability-grid-cell--preview-add" : " availability-grid-cell--preview-remove";
                  } else if (isSelected) {
                    // Keep existing selections visible during drag
                    cellClass += " availability-grid-cell--selected";
                  } else {
                    cellClass += " availability-grid-cell--default";
                  }
                } else {
                  // Not dragging - show normal selected state
                  if (isSelected) {
                    cellClass += " availability-grid-cell--selected";
                  } else {
                    cellClass += " availability-grid-cell--default";
                  }
                }

                return (
                  <div
                    key={dayIndex}
                    className={cellClass}
                    onMouseDown={() => handleMouseDown(dayIndex, timeIndex)}
                    onMouseEnter={() => handleMouseEnter(dayIndex, timeIndex)}
                    onMouseUp={handleMouseUp}
                  />
                );
              })}
            </div>
          ))}
        </div>
      </div>

      {/* Selection Info */}
      <Text fontSize="sm">
        Selected {selectedCells.size} time slots
      </Text>
    </VStack>
  );
};

export default AvailabilityGrid;